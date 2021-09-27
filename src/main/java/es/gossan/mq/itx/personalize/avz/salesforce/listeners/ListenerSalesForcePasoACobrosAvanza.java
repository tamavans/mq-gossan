package es.gossan.mq.itx.personalize.avz.salesforce.listeners;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessagePasoACobrosDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.data.bi.FacturasBIService;
import es.gossan.mq.it.data.co.CarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.itx.personalize.avz.salesforce.connector.AvzSalesForceSyncConnector;

@Component("listenerSalesForcePasoACobrosAvanza")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerSalesForcePasoACobrosAvanza implements ActionListener {

    private final Log LOGGER = LogFactory.getLog(ListenerSalesForcePasoACobrosAvanza.class);

    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AvzSalesForceSyncConnector avzSalesForceSyncConnector;
    @Autowired
    private CarteraCOService carteraCOService;
    @Autowired
    private FacturasBIService facturasBIService;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessagePasoACobrosDTO messagePasoACobros = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePasoACobrosDTO>() {
            });

            syncClienteSinDeuda(facturasBIService.findHeader(new FacturaBIDTO(messagePasoACobros.getNumFactInterno())).getCodCliente());
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
            relanzarMensaje(message);
        }

        return error;
    }

    private void syncClienteSinDeuda(Long codCliente) throws DataErrorException, DataRuleException {
        Double deuda = carteraCOService.obtenerImporteClienteCartera(new ClienteCCDTO(codCliente));

        if (deuda == null || deuda <= 0) {
            deuda = 0d;
        }

        avzSalesForceSyncConnector.syncClienteConDeuda(new ClienteCCDTO(codCliente), deuda);

        LOGGER.info("CodCliente: " + codCliente + " --> Importe: " + deuda);
    }

    private void relanzarMensaje(MessageMQDTO message) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessagePasoACobrosDTO messagePasoACobros = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessagePasoACobrosDTO>() {
            });

            // Relanzamos el mensaje sólo si el código de ejecución es menor de 4
            if (messagePasoACobros.getCodEjecucion() < 4) {
                messagePasoACobros.setCodEjecucion(messagePasoACobros.getCodEjecucion() + 1);

                messageMQService
                        .create(new MessageMQDTO(mapper.writeValueAsString(messagePasoACobros), new QueueMQDTO(ConstantesMQ.Queues.PASO_A_COBROS)));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
