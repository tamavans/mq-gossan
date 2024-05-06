package es.gossan.mq.it.thirdparties.paymefy.connector;

import java.util.ArrayList;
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
import es.gossan.common.dto.app.co.cobros.DevolucionDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.utils.formatters.GosFormatter;
import es.gossan.it.paymefy.client.api.InvoicesApi;
import es.gossan.it.paymefy.client.model.InvoiceConceptDTO;
import es.gossan.it.paymefy.client.model.InvoiceDTO;
import es.gossan.it.paymefy.client.model.InvoiceRequestDTO;
import es.gossan.it.paymefy.client.model.InvoiceUpdateRequestDTO;
import es.gossan.it.paymefy.client.model.PayerDTO;
import es.gossan.it.paymefy.client.model.PaymefyConstantes;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;

/**
 * @deprecated Cuando Parlem deje de usar la versión legacy de Paymefy se puede eliminar
 */
@Deprecated
public class PaymefyLegazyConnectorImpl implements PaymefyConnector {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private AuthenticationService authenticationService;
    private InvoicesApi invoicesApi = null;
    private long customerId;

    public PaymefyLegazyConnectorImpl(String url, long customerId, AuthenticationService authenticationService) {
        this(url, customerId, authenticationService, null);
    }

    public PaymefyLegazyConnectorImpl(String url, long customerId, AuthenticationService authenticationService, InvoicesApi invoicesApi) {

        HttpLoggingInterceptor httpLoggingInterceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {

            @Override
            public void log(String message) {
                if (logger.isDebugEnabled())
                    logger.debug(message);
            }
        });
        httpLoggingInterceptor.setLevel(Level.BODY);

        this.authenticationService = authenticationService;
        this.customerId = customerId;

        if (invoicesApi != null) {
            this.invoicesApi = invoicesApi;
        } else {
            this.invoicesApi = new InvoicesApi();
            this.invoicesApi.getApiClient().setBasePath(url);
            this.invoicesApi.getApiClient().setLoggingInterceptor(httpLoggingInterceptor);
        }
    }

    @Override
    public void createInvoice(long invoiceId, String collectorAlias, DevolucionDTO devolucion, IntroCarteraCODTO introCartera)
            throws DataErrorException {
        try {
            InvoiceDTO invoice = new InvoiceDTO();
            InvoiceRequestDTO invoiceRequest = new InvoiceRequestDTO();
            PayerDTO payer = new PayerDTO();
            StringBuilder strBuilder = null;

            invoice.setId(invoiceId);
            invoice.setNumber(introCartera.getFactura().getNumFactura());

            if (introCartera.getCodOrigenIntro() == CodigoProcesoPagoEnum.PASO_COBROS.getId()) {
                invoice.setAmount(introCartera.getImpDebe());
            } else {
                invoice.setAmount(introCartera.getImpHaber());
            }

            invoice.setCurrency("EUR");
            invoice.setDueDate(introCartera.getFactura().getFecVencimiento());
            invoice.setSepaCode(devolucion.getMotivo());
            invoice.setIssueId(introCartera.getCodIncidencia());
            invoice.setReturnDate(devolucion.getFecha());
            invoice.setConcepts(conceptos(introCartera.getFactura(), invoice.getAmount()));

            // Información extra
            payer.setId(introCartera.getFactura().getClienteDTO().getId());
            payer.setNIF(introCartera.getFactura().getClienteDTO().getTxtIndfiscal());
            payer.setName(introCartera.getFactura().getClienteDTO().getTxtNombre());

            strBuilder = new StringBuilder();

            if (!StringUtils.isBlank(introCartera.getFactura().getClienteDTO().getTxtApellido())) {
                strBuilder.append(introCartera.getFactura().getClienteDTO().getTxtApellido());
            }

            if (!StringUtils.isBlank(introCartera.getFactura().getClienteDTO().getTxtLastApellido())) {
                if (!StringUtils.isBlank(strBuilder.toString())) {
                    strBuilder.append(" ");
                }

                strBuilder.append(introCartera.getFactura().getClienteDTO().getTxtLastApellido());
            }

            payer.setLastName(strBuilder.toString());

            payer.setEmail(introCartera.getFactura().getClienteDTO().getTxtEmail());

            if (!StringUtils.isBlank(introCartera.getFactura().getClienteDTO().getTxtNumtelf1())) {
                try {
                    payer.setPhone(Long.parseLong(introCartera.getFactura().getClienteDTO().getTxtNumtelf1()));
                } catch (NumberFormatException e) {
                    // No lo establecemos
                }
            }

            if (!StringUtils.isBlank(introCartera.getFactura().getClienteDTO().getTxtNumtelf2())) {
                try {
                    payer.setPhone(Long.parseLong(introCartera.getFactura().getClienteDTO().getTxtNumtelf2()));
                } catch (NumberFormatException e) {
                    // No lo establecemos
                }
            }

            // Información extra
            payer.setZipCode(introCartera.getFactura().getClienteDTO().getDirecciones().get(0).getDireccion().getCodPostal());
            payer.setBirthDate(introCartera.getFactura().getClienteDTO().getFecNacimiento());
            // Información extra

            invoiceRequest.setCustomerId(customerId);
            invoiceRequest.setInvoice(invoice);
            invoiceRequest.setPayer(payer);

            /*
             * Si no tenemos en el dto la información de cartera, es que no se ha podido aplicar la devolución porque ya estaba devuelte, en este caso
             * paymefy quiere que se le notifique también, pero estableciendo como estas STOP_CLAIM
             */
            if (devolucion.getCartera() == null) {
                invoiceRequest.setStatus(PaymefyConstantes.InvoiceStatus.STOP_CLAIM.name());
            }

            String sessionId = authenticationService.login();

            invoicesApi.create(sessionId, invoiceRequest);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    private List<InvoiceConceptDTO> conceptos(FacturaBIDTO factura, double deuda) {
        List<InvoiceConceptDTO> listInvoiceConcept = null;
        InvoiceConceptDTO invoiceConcept = null;

        listInvoiceConcept = new ArrayList<>();
        double sumAmount = 0;

        for (FacturaConceptoBIDTO concepto : factura.getConceptos()) {
            if (concepto.getTipConcepto() != TipoConcepto.DESCUENTO.getValue()) {
                invoiceConcept = new InvoiceConceptDTO();

                invoiceConcept.setName(concepto.getDesConcepto().trim());

                if (concepto.getIndDebe() == 1) {
                    invoiceConcept.setAmount(concepto.getImpFacturable());
                } else {
                    invoiceConcept.setAmount(concepto.getImpFacturable() * -1);
                }

                listInvoiceConcept.add(invoiceConcept);

                sumAmount = sumAmount + invoiceConcept.getAmount();
            }
        }

        if (deuda < sumAmount) {
            invoiceConcept = new InvoiceConceptDTO();

            invoiceConcept.setName("Saldo a favor");

            invoiceConcept.setAmount(deuda - sumAmount);

            listInvoiceConcept.add(invoiceConcept);
        }

        return listInvoiceConcept;
    }

    @Override
    public void updateInvoice(String collectorAlias, CarteraCODTO carteraOriginal, IntroCarteraCODTO introCarteraCreado) throws DataErrorException {
        try {
            Double deuda;
            InvoiceUpdateRequestDTO invoiceUpdateRequest;

            invoiceUpdateRequest = new InvoiceUpdateRequestDTO();
            invoiceUpdateRequest.setCustomerId(customerId);
            invoiceUpdateRequest.setInvoiceId(carteraOriginal.getId());

            deuda = (double) Math
                    .round((carteraOriginal.getImpSaldo() - introCarteraCreado.getImpHaber()) * GosFormatter.Numerics.Redondeo.DOS_DECIMALES)
                    / GosFormatter.Numerics.Redondeo.DOS_DECIMALES;

            if (deuda > 0) { // Actualizo la deuda
                invoiceUpdateRequest.setAmount(deuda);
            } else { // Doy la duda por pagada

                if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_MANUAL.getId()) {
                    invoiceUpdateRequest.setStatus(PaymefyConstantes.InvoiceStatus.STOP_CLAIM.name());
                } else if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_TARJETA.getId()) {
                    invoiceUpdateRequest.setStatus(PaymefyConstantes.InvoiceStatus.PAID.name());
                    invoiceUpdateRequest.setPaymentMethod(PaymefyConstantes.InvoicePaymentMethod.CREDIT_CARD.name());
                } else if (introCarteraCreado.getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_TRANSFERENCIA.getId()) {
                    invoiceUpdateRequest.setStatus(PaymefyConstantes.InvoiceStatus.PAID.name());
                    invoiceUpdateRequest.setPaymentMethod(PaymefyConstantes.InvoicePaymentMethod.BANK_TRANSFER.name());
                } else {
                    invoiceUpdateRequest.setStatus(PaymefyConstantes.InvoiceStatus.PAID.name());
                    invoiceUpdateRequest.setPaymentMethod(PaymefyConstantes.InvoicePaymentMethod.OTHER.name());
                }

                invoiceUpdateRequest.setComments(introCarteraCreado.getTxtObservaciones());
            }

            String sessionId = authenticationService.login();

            invoicesApi.update(sessionId, invoiceUpdateRequest);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }
}
