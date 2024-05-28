package es.gossan.mq.it.thirdparties.paymefy.connector;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.squareup.okhttp.logging.HttpLoggingInterceptor;
import com.squareup.okhttp.logging.HttpLoggingInterceptor.Level;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.FacturaConceptoBIDTO;
import es.gossan.common.dto.app.bi.facturacion.TipoConcepto;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.co.cobros.DevolucionDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.it.paymefy.v1.client.api.OperationsApi;
import es.gossan.it.paymefy.v1.client.model.ConceptDTO;
import es.gossan.it.paymefy.v1.client.model.CurrencyEnum;
import es.gossan.it.paymefy.v1.client.model.CustomFieldDTO;
import es.gossan.it.paymefy.v1.client.model.CustomerDTO;
import es.gossan.it.paymefy.v1.client.model.GenderEnum;
import es.gossan.it.paymefy.v1.client.model.LanguageEnum;
import es.gossan.it.paymefy.v1.client.model.LocationDTO;
import es.gossan.it.paymefy.v1.client.model.OperationDTO;
import es.gossan.it.paymefy.v1.client.model.OperationStatusEnum;
import es.gossan.it.paymefy.v1.client.model.PaymentDTO;
import es.gossan.it.paymefy.v1.client.model.PaymentMethodEnum;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;

public class PaymefyConnectorImpl implements PaymefyConnector {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private String apiKey;
    private OperationsApi operationsApi = null;

    public PaymefyConnectorImpl(String url, String apiKey) {
        this(url, apiKey, null);
    }

    public PaymefyConnectorImpl(String url, String apiKey, OperationsApi operationsApi) {

        HttpLoggingInterceptor httpLoggingInterceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {

            @Override
            public void log(String message) {
                if (logger.isDebugEnabled())
                    logger.debug(message);
            }
        });

        httpLoggingInterceptor.setLevel(Level.BODY);

        this.apiKey = apiKey;

        if (operationsApi != null) {
            this.operationsApi = operationsApi;
        } else {
            this.operationsApi = new OperationsApi();
            this.operationsApi.getApiClient().setBasePath(url);
            this.operationsApi.getApiClient().setLoggingInterceptor(httpLoggingInterceptor);
        }
    }

    @Override
    public void createInvoice(long invoiceId, String collectorAlias, DevolucionDTO devolucion, IntroCarteraCODTO introCartera)
            throws DataErrorException {
        try {
            // El parámetro collectorAlias es obligatorio según informa Paymefy
            if (StringUtils.isBlank(collectorAlias))
                return;

            OperationDTO operation = new OperationDTO();

            operation.setTitle(introCartera.getFactura().getNumFactura());

            /*
             * Si no tenemos en el dto la información de cartera, es que no se ha podido aplicar la devolución porque ya estaba devuelta, en este caso
             * paymefy quiere que se le notifique también, pero estableciendo como estas DISCARDED
             */
            if (devolucion.getCartera() == null) {
                operation.setStatus(OperationStatusEnum.DISCARDED);
            } else {
                operation.setStatus(OperationStatusEnum.PENDING);
            }

            operation.setDueDate(introCartera.getFactura().getFecVencimiento());
            operation.setCurrency(CurrencyEnum.EUR);
            operation.setItems(items(introCartera.getFactura(),
                    introCartera.getCodOrigenIntro() == CodigoProcesoPagoEnum.PASO_COBROS.getId() ? introCartera.getImpDebe()
                            : introCartera.getImpHaber()));
            operation.setCustomers(customers(introCartera));
            operation.setCustomFields(new ArrayList<>());

            if (introCartera.getCodIncidencia() != null)
                operation.getCustomFields().add(new CustomFieldDTO("IssueId", introCartera.getCodIncidencia().toString()));

            operation.getCustomFields().add(new CustomFieldDTO("InvoiceNumber", introCartera.getFactura().getNumFactura()));
            operation.getCustomFields()
                    .add(new CustomFieldDTO("InvoiceReturnDate", new SimpleDateFormat(GosFormatter.Date.DATE_FORMAT).format(devolucion.getFecha())));

            if (introCartera.getFactura().getNumSerieBIDTO() != null)
                operation.getCustomFields().add(new CustomFieldDTO("BillingSeries", introCartera.getFactura().getNumSerieBIDTO().getName()));

            operation.getCustomFields()
                    .add(new CustomFieldDTO("CustomerCategory", introCartera.getFactura().getClienteDTO().getCatCliente().getName()));

            operation.getCustomFields().add(new CustomFieldDTO("SepaReturnCode", devolucion.getMotivo()));

            operationsApi.upsertBlock(apiKey, collectorAlias, Long.toString(invoiceId), operation);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public void updateInvoice(String collectorAlias, CarteraCODTO carteraOriginal, IntroCarteraCODTO introCarteraCreado) throws DataErrorException {
        // El parámetro collectorAlias es obligatorio según informa Paymefy
        if (StringUtils.isBlank(collectorAlias))
            return;

        OperationDTO operation;

        try {
            // Intento obtener la factura, si no existe se producidra un 404 y en ese caso no tenemos que actualizar
            operation = operationsApi.getByExternalId(apiKey, collectorAlias, carteraOriginal.getId().toString());
        } catch (ApiException e) {
            if (e.getCode() == HttpStatus.SC_NOT_FOUND) {
                return;
            } else {
                throw new DataErrorException(e.getResponseBody(), e);
            }
        }

        try {
            if (!operation.getStatus().equals(OperationStatusEnum.CHARGED) && introCarteraCreado.getImpHaber() > 0) {
                PaymentDTO payment = new PaymentDTO();

                payment.setPaymentExternalId(introCarteraCreado.getCodIntroCartera().toString());
                payment.setCustomerExternalId(carteraOriginal.getCodCliente().toString());

                if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_MANUAL.getId()) {
                    payment.setMethod(PaymentMethodEnum.CASH);
                } else if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_TARJETA.getId()) {
                    payment.setMethod(PaymentMethodEnum.CREDIT_CARD);
                } else if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_TRANSFERENCIA.getId()) {
                    payment.setMethod(PaymentMethodEnum.BANK_TRANSFER);
                } else {
                    payment.setMethod(PaymentMethodEnum.OTHER);
                }

                payment.setAmount((int) Math.round(introCarteraCreado.getImpHaber() * 100));
                payment.setCurrency(CurrencyEnum.EUR);

                Date now = new Date();

                if (introCarteraCreado.getFecIntro().compareTo(now) > 0)
                    payment.setPaymentDate(now);
                else
                    payment.setPaymentDate(introCarteraCreado.getFecIntro());

                if (Math.abs((double) (payment.getAmount() - operation.getPendingAmount())) == 1d)
                    payment.setAmount(operation.getPendingAmount());

                operationsApi.addPayment(apiKey, collectorAlias, carteraOriginal.getId().toString(), payment);
            }
        } catch (ApiException e) {
            // Si la operación ya está pagada no hacemos nada
            if (e.getCode() != HttpStatus.SC_BAD_REQUEST || !StringUtils.containsIgnoreCase(e.getResponseBody(), "operation_already_paid")) {
                throw new DataErrorException(e.getResponseBody(), e);
            }
        }
    }

    private List<ConceptDTO> items(FacturaBIDTO factura, double deuda) {
        List<ConceptDTO> listConcept = new ArrayList<>();
        ConceptDTO concept;
        int sumAmountCentimos = 0;

        for (FacturaConceptoBIDTO facturaConceptoLoop : factura.getConceptos()) {
            if (facturaConceptoLoop.getTipConcepto() != TipoConcepto.DESCUENTO.getValue()) {
                concept = new ConceptDTO();

                concept.setConcept(facturaConceptoLoop.getDesConcepto().trim());

                if (facturaConceptoLoop.getIndDebe() == 1) {
                    concept.setAmount((int) Math.round(facturaConceptoLoop.getImpFacturable() * 100));
                } else {
                    concept.setAmount((int) Math.round(facturaConceptoLoop.getImpFacturable() * -100));
                }

                concept.setCurrency(CurrencyEnum.EUR);

                listConcept.add(concept);

                sumAmountCentimos = sumAmountCentimos + concept.getAmount();
            }
        }

        int deudaCentimos = (int) Math.round(deuda * 100);

        if (deudaCentimos < sumAmountCentimos) {
            concept = new ConceptDTO();

            concept.setConcept("Saldo a favor");
            concept.setAmount(deudaCentimos - sumAmountCentimos);
            concept.setCurrency(CurrencyEnum.EUR);

            listConcept.add(concept);
        }

        return listConcept;
    }

    private List<CustomerDTO> customers(IntroCarteraCODTO introCartera) {
        CustomerDTO customer = new CustomerDTO();

        customer.setExternalId(introCartera.getFactura().getClienteDTO().getId().toString());
        customer.setName(introCartera.getFactura().getClienteDTO().getTxtNombre());
        customer.setLongName(introCartera.getFactura().getClienteDTO().getName());
        customer.setEmailAddresses(new ArrayList<>());

        if (StringUtils.isNotBlank(introCartera.getFactura().getClienteDTO().getTxtEmail())) {
            for (String emailLoop : UtilsEnum.instance.tokenizer(introCartera.getFactura().getClienteDTO().getTxtEmail())) {
                customer.getEmailAddresses().add(emailLoop);
            }
        }

        customer.setPhones(new ArrayList<>());

        if (StringUtils.isNotBlank(introCartera.getFactura().getClienteDTO().getTxtNumtelf1())) {
            customer.getPhones().add(introCartera.getFactura().getClienteDTO().getTxtNumtelf1().trim());
        }

        if (StringUtils.isNotBlank(introCartera.getFactura().getClienteDTO().getTxtNumtelf2())) {
            customer.getPhones().add(introCartera.getFactura().getClienteDTO().getTxtNumtelf2().trim());
        }

        customer.setBirthDate(introCartera.getFactura().getClienteDTO().getFecNacimiento());
        customer.setTin(introCartera.getFactura().getClienteDTO().getTxtIndfiscal());

        if (introCartera.getFactura().getClienteDTO().getIndGenero() != null) {
            switch (introCartera.getFactura().getClienteDTO().getIndGenero()) {
                case 1:
                    customer.setGender(GenderEnum.MALE);
                    break;
                case 2:
                    customer.setGender(GenderEnum.FEMALE);
                    break;
                default:
                    customer.setGender(GenderEnum.NOT_KNOWN);
            }
        }

        customer.setIsCompany(introCartera.getFactura().getClienteDTO().getTipoIdentificador().getId().equals(TipoIdentificacionEnum.CIF.getValue()));

        if (introCartera.getFactura().getClienteDTO().getAttributeMap().get(Constantes.Atributos.LOCALE_CLIENTE) != null) {
            switch (introCartera.getFactura().getClienteDTO().getAttributeMap().get(Constantes.Atributos.LOCALE_CLIENTE)) {
                case Constantes.Languages.CATALAN:
                    customer.setLanguage(LanguageEnum.CATALAN);
                    break;
                case Constantes.Languages.ENGLISH:
                    customer.setLanguage(LanguageEnum.ENGLISH);
                    break;
                default:
                    customer.setLanguage(LanguageEnum.SPANISH);
            }
        }

        // Tomamos los datos de la dirección desde factura, ya que esta será la dirección de facturación
        customer.setLocation(new LocationDTO());
        customer.getLocation().setAddress(introCartera.getFactura().getTxtCalle());
        customer.getLocation().setCity(introCartera.getFactura().getTxtLocalidad());
        customer.getLocation().setZipCode(introCartera.getFactura().getCodPostal());

        if (StringUtils.isNotBlank(introCartera.getFactura().getLocalidad().getPaisGEDTO().getCodIso()))
            customer.getLocation().setCountry(introCartera.getFactura().getLocalidad().getPaisGEDTO().getCodIso());

        return Collections.singletonList(customer);
    }
}
