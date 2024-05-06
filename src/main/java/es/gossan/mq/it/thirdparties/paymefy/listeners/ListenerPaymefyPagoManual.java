package es.gossan.mq.it.thirdparties.paymefy.listeners;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.bi.facturacion.NumSerieBIDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.messages.MessagePagoManualDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.ErrorManager;
import es.gossan.mq.it.data.bi.NumSerieBIService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;

@Component("listenerPaymefyPagoManual")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyPagoManual implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPaymefyPagoManual.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private ClientesCCService clienteCCBusiness;
    @Autowired
    protected PaymefyConnector paymefyConnector;
    @Autowired
    private ErrorManager errorManager;
    @Autowired
    private NumSerieBIService numSerieBIService;

    @PostConstruct
    public void ini() throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_PAYMEFY_PAGO_MANUAL");

        if (email.isPresent()) {
            errorManager.setNotificationEmail(email.get().getValor());
        }
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        MessagePagoManualDTO messagePagoManual = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            messagePagoManual = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePagoManualDTO>() {
            });

            if (messagePagoManual.getIntroCarteraCreado().getCodOrigenIntro() == CodigoProcesoPagoEnum.PAGO_BANCARIO.getId()
                    || messagePagoManual.getIntroCarteraCreado().getCodOrigenIntro() == CodigoProcesoPagoEnum.PAYME.getId()) {
                return null;
            }

            // Verificamos si la serie de facturación está en la lista negra, si es así finalizamos el proceso
            Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.PAGO_MANUAL_NOTIFICAR_PAYMEFY_SERIES_FACTURACION_LISTA_NEGRA);
            if (param.isPresent()) {
                String[] valorMultiple = param.get().getValorMultiple();

                if (valorMultiple != null) {
                    List<Long> seriesFacturacionListaNegra = new ArrayList<>();

                    for (String valor : valorMultiple) {
                        seriesFacturacionListaNegra.add(Long.parseLong(valor.trim()));
                    }

                    if (messagePagoManual.getCartera().getId() != null) {
                        NumSerieBIDTO serie = null;

                        // Si la factura está informada obtenemos la serie de esta, en otro caso la obtenemos del cliente
                        if (messagePagoManual.getCartera().getFactura() != null
                                && messagePagoManual.getCartera().getFactura().getNumSerieBIDTO() != null) {
                            serie = messagePagoManual.getCartera().getFactura().getNumSerieBIDTO();
                        } else {
                            ClienteCCDTO cliente = clienteCCBusiness.findById(new ClienteCCDTO(messagePagoManual.getCartera().getCodCliente()));
                            serie = cliente.getNumSerie();
                        }

                        if (!seriesFacturacionListaNegra.isEmpty() && serie != null && seriesFacturacionListaNegra.contains(serie.getId())) {
                            return null;
                        }
                    }
                }
            }

            paymefyConnector.updateInvoice(collectorAlias(messagePagoManual.getCartera().getFactura()), messagePagoManual.getCartera(),
                    messagePagoManual.getIntroCarteraCreado());

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(messagePagoManual.getIntroCarteraCreado().getCodCliente());
            errorManagerDto.setNumFactura(messagePagoManual.getIntroCarteraCreado().getFactura().getNumFactura());

            errorManager.trySuccess(message, errorManagerDto, this.getClass().getName());
        } catch (Exception ex) {
            if (LOGGER.isErrorEnabled())
                LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            Long codCliente = null;
            if (messagePagoManual != null && messagePagoManual.getIntroCarteraCreado() != null) {
                codCliente = messagePagoManual.getIntroCarteraCreado().getCodCliente();
            }

            String numFactura = null;
            if (messagePagoManual != null//
                    && messagePagoManual.getIntroCarteraCreado() != null //
                    && messagePagoManual.getIntroCarteraCreado().getFactura() != null) {
                numFactura = messagePagoManual.getIntroCarteraCreado().getFactura().getNumFactura();
            }

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(codCliente);
            errorManagerDto.setNumFactura(numFactura);

            errorManager.tryError(message, errorManagerDto, this.getClass().getName(), ex.getMessage());
        }

        return error;
    }

    private String collectorAlias(FacturaBIDTO factura) throws DataRuleException, DataErrorException {
        NumSerieBIDTO numSerie = null;

        if (factura.getNumSerieBIDTO() != null) {
            if (StringUtils.isNotBlank(factura.getNumSerieBIDTO().getAliasPaymefy())) {
                numSerie = factura.getNumSerieBIDTO();
            } else if (factura.getNumSerieBIDTO().getDtoID() != null && factura.getNumSerieBIDTO().getDtoID() > 0) {
                numSerie = numSerieBIService.findById(factura.getNumSerieBIDTO());
            }
        }

        if (numSerie == null || StringUtils.isBlank(numSerie.getAliasPaymefy())) {
            return null;
        } else {
            return numSerie.getAliasPaymefy();
        }
    }
}
