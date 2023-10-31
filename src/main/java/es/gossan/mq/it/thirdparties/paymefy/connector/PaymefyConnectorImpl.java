package es.gossan.mq.it.thirdparties.paymefy.connector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.squareup.okhttp.logging.HttpLoggingInterceptor;
import com.squareup.okhttp.logging.HttpLoggingInterceptor.Level;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.FacturaConceptoBIDTO;
import es.gossan.common.dto.app.bi.facturacion.TipoConcepto;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.co.cobros.CollectionsCODTO;
import es.gossan.common.dto.app.co.cobros.DevolucionDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.it.paymefy.v1.client.api.OperationsApi;
import es.gossan.it.paymefy.v1.client.model.ConceptDTO;
import es.gossan.it.paymefy.v1.client.model.CurrencyEnum;
import es.gossan.it.paymefy.v1.client.model.CustomerDTO;
import es.gossan.it.paymefy.v1.client.model.OperationDTO;
import es.gossan.it.paymefy.v1.client.model.OperationStatusEnum;
import es.gossan.it.paymefy.v1.client.model.PaymentDTO;
import es.gossan.it.paymefy.v1.client.model.PaymentMethodEnum;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;

public class PaymefyConnectorImpl implements PaymefyConnector {

    private static final int HTTP_STATUS_CODE_404 = 404;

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
            OperationDTO operation = new OperationDTO();

            operation.setTitle(introCartera.getFactura().getNumFactura());

            /*
             * Si no tenemos en el dto la información de cartera, es que no se ha podido aplicar la devolución porque ya estaba devuelta, en este caso
             * paymefy quiere que se le notifique también, pero estableciendo como estas STOP_CLAIM
             */
            if (devolucion.getCartera() == null) {
                operation.setStatus(OperationStatusEnum.DISCARDED); // TODO ¿Cuál es el estado equivalente a STOP_CLAIM?
            } else {
                operation.setStatus(OperationStatusEnum.PENDING); // TODO ¿Cuál es el estado inicial?
            }

            operation.setDueDate(introCartera.getFactura().getFecVencimiento());
            operation.setCurrency(CurrencyEnum.EUR);
            operation.setItems(items(introCartera.getFactura(),
                    introCartera.getCodOrigenIntro() == CodigoProcesoPagoEnum.PASO_COBROS.getId() ? introCartera.getImpDebe()
                            : introCartera.getImpHaber()));
            operation.setCustomers(customers(introCartera));

            operationsApi.upsertBlock(apiKey, collectorAlias, Long.toString(invoiceId), operation);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public void updateInvoice(String collectorAlias, CollectionsCODTO collections, CarteraCODTO cartera) throws DataErrorException {
        try {
            // Intento obtener la factura, si no existe se producidra un 404 y en ese caso no tenemos que actualizar
            operationsApi.get(apiKey, collectorAlias, cartera.getId().toString());
        } catch (ApiException e) {
            if (e.getCode() == HTTP_STATUS_CODE_404) {
                return;
            } else {
                throw new DataErrorException(e.getResponseBody(), e);
            }
        }

        try {
            PaymentDTO payment = new PaymentDTO();

            payment.setCustomerExternalId(cartera.getCodCliente().toString());

            Double deuda = (double) Math.round((cartera.getImpSaldo() - collections.getImporte()) * GosFormatter.Numerics.Redondeo.DOS_DECIMALES)
                    / GosFormatter.Numerics.Redondeo.DOS_DECIMALES;

            if (deuda <= 0) { // Doy la deuda por pagada
                if (collections.getCodProceso() == CodigoProcesoPagoEnum.PAGO_MANUAL.getId()) {
                    payment.setMethod(PaymentMethodEnum.CASH);
                } else if (collections.getCodProceso() == CodigoProcesoPagoEnum.PAGO_TARJETA.getId()) {
                    payment.setMethod(PaymentMethodEnum.CREDIT_CARD);
                } else if (collections.getCodProceso() == CodigoProcesoPagoEnum.PAGO_TRANSFERENCIA.getId()) {
                    payment.setMethod(PaymentMethodEnum.BANK_TRANSFER);
                } else {
                    payment.setMethod(PaymentMethodEnum.OTHER);
                }
            }

            payment.setPaymentDate(collections.getFecCargo());

            operationsApi.addPayment(apiKey, collectorAlias, cartera.getId().toString(), payment);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    private List<ConceptDTO> items(FacturaBIDTO factura, double deuda) {
        List<ConceptDTO> listConcept = new ArrayList<>();
        ConceptDTO concept;
        double sumAmount = 0;

        for (FacturaConceptoBIDTO facturaConceptoLoop : factura.getConceptos()) {
            if (facturaConceptoLoop.getTipConcepto() != TipoConcepto.DESCUENTO.getValue()) {
                concept = new ConceptDTO();

                concept.setConcept(facturaConceptoLoop.getDesConcepto().trim());

                if (facturaConceptoLoop.getIndDebe() == 1) {
                    concept.setAmount(facturaConceptoLoop.getImpFacturable());
                } else {
                    concept.setAmount(facturaConceptoLoop.getImpFacturable() * -1);
                }

                concept.setCurrency(CurrencyEnum.EUR);

                listConcept.add(concept);

                sumAmount = sumAmount + concept.getAmount();
            }
        }

        if (deuda < sumAmount) {
            concept = new ConceptDTO();

            concept.setConcept("Saldo a favor");
            concept.setAmount(deuda - sumAmount);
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

        return Collections.singletonList(customer);
    }
}
