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

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.data.co.CarteraCOService;
import es.gossan.mq.it.data.co.IntroCarteraCOService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.itx.personalize.avz.salesforce.connector.AvzSalesForceSyncConnector;

@Component("listenerSalesForceDevolucionAvanza")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerSalesForceDevolucionAvanza implements ActionListener {

    private final Log LOGGER = LogFactory.getLog(ListenerSalesForceDevolucionAvanza.class);

    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private AvzSalesForceSyncConnector avzSalesForceSyncConnector;
    @Autowired
    private CarteraCOService carteraCOService;
    @Autowired
    private IntroCarteraCOService introCarteraCOBusiness;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.setSerializationInclusion(Include.NON_NULL);
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            MessageDevolucionDTO messageDevolucion = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageDevolucionDTO>() {
            });

            IntroCarteraCODTO introCartera = new IntroCarteraCODTO();
            introCartera.setCodIntroCartera(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));
            // Aunque en el mapper se considera como id la propiedad codIntroCartera cuando hacemos la petición a través del servicio REST
            // para hacer la búsqueda por id hay que usar la propiedad id
            introCartera.setId(Long.parseLong(messageDevolucion.getDevolucion().getRefInterna()));

            introCartera = introCarteraCOBusiness.findById(introCartera);

            syncClienteSinDeuda(introCartera.getCodCliente());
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

            MessageDevolucionDTO messageDevolucion = mapper.readValue(message.getMessage().getBytes(), new TypeReference<MessageDevolucionDTO>() {
            });

            // Relanzamos el mensaje sólo si el código de ejecución es menos de 4
            if (messageDevolucion.getCodEjecucion() < 4) {
                messageDevolucion.setCodEjecucion(messageDevolucion.getCodEjecucion() + 1);

                messageMQService
                        .create(new MessageMQDTO(mapper.writeValueAsString(messageDevolucion), new QueueMQDTO(ConstantesMQ.Queues.DEVOLUCION)));
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
