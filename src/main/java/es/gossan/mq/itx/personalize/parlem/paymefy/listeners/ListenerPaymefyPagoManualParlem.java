package es.gossan.mq.itx.personalize.parlem.paymefy.listeners;

import java.util.Optional;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.co.cobros.CodigoProcesoPagoEnum;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessagePagoManualDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.paymefy.connector.PaymefyConnector;

@Component("listenerPaymefyPagoManualParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPaymefyPagoManualParlem implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPaymefyPagoManualParlem.class);

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    @Lazy
    private PaymefyConnector paymefyConnector;
    @Autowired
    private MessageMQService messageMQService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessagePagoManualDTO messagePagoManual = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePagoManualDTO>() {
            });

            if (messagePagoManual.getCollections().getCodProceso() == CodigoProcesoPagoEnum.PAGO_BANCARIO.getId()
                    || messagePagoManual.getCollections().getCodProceso() == CodigoProcesoPagoEnum.PAYME.getId()) {
                return null;
            }

            Optional<ParamGSDTO> paramCustomerId = gsParamService.find(FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);
            if (!paramCustomerId.isPresent())
                return ErrorMQBuilder.create.from(this.getClass(), "Falta parámetro " + FinalParamGSEnum.PAYMEFY_CUSTOMER_ID);

            paymefyConnector.updateInvoice(Integer.parseInt(paramCustomerId.get().getValor()), messagePagoManual.getCollections(),
                    messagePagoManual.getCartera());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            relanzarMensaje(message);
        }

        return error;
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessagePagoManualDTO messagePagoManual = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePagoManualDTO>() {
            });

            // Relanzamos el mensaje sólo si el código de ejecución es menos de 4
            if (messagePagoManual.getCodEjecucion() < 4) {
                messagePagoManual.setCodEjecucion(messagePagoManual.getCodEjecucion() + 1);

                messageMQService
                        .create(new MessageMQDTO(mapper.writeValueAsString(messagePagoManual), new QueueMQDTO(ConstantesMQ.Queues.PAGO)));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
