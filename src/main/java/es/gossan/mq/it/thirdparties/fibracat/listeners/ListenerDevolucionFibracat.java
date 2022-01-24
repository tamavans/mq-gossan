package es.gossan.mq.it.thirdparties.fibracat.listeners;

import java.util.Arrays;
import java.util.Optional;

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

import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.messages.MessageDevolucionDTO;
import es.gossan.it.fibracat.client.api.InvoicesApi;
import es.gossan.it.fibracat.client.model.Paid;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.data.system.GSParamService;

@Component("listenerDevolucionFibracat")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerDevolucionFibracat implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerDevolucionFibracat.class);

    private static final int TIMEOUT = 1_000 * 60 * 5; // Minutes

    @Autowired
    private GSParamService gsParamService;
    @Autowired
    private MessageMQService messageMQService;
    @Autowired
    private ObjectMapper objectMapper;

    private InvoicesApi invoicesApi;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            Optional<ParamGSDTO> paramUrl = gsParamService.find(FinalParamGSEnum.FIBRACAT_API_URL);
            if (!paramUrl.isPresent())
                return ErrorMQBuilder.create.from(this.getClass(), "Falta parámetro " + FinalParamGSEnum.FIBRACAT_API_URL);

            Optional<ParamGSDTO> paramKey = gsParamService.find(FinalParamGSEnum.FIBRACAT_API_KEY);
            if (!paramKey.isPresent())
                return ErrorMQBuilder.create.from(this.getClass(), "Falta parámetro " + FinalParamGSEnum.FIBRACAT_API_KEY);

            invoicesApi = new InvoicesApi();
            invoicesApi.getApiClient().setBasePath(paramUrl.get().getValor()).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);

            MessageDevolucionDTO messageDevolucion = objectMapper.readValue(message.getMessage().getBytes(),
                    new TypeReference<MessageDevolucionDTO>() {
                    });

            Paid paid = new Paid();

            if (messageDevolucion.getDevolucion() != null && messageDevolucion.getDevolucion().getCartera() != null) {

                paid.setAmount(messageDevolucion.getDevolucion().getCartera().getImpSaldo());
                paid.setCustomerId(messageDevolucion.getDevolucion().getCartera().getCodCliente());

                if (messageDevolucion.getDevolucion().getCartera().getFactura() != null) {
                    paid.setInvoiceId(messageDevolucion.getDevolucion().getCartera().getFactura().getId());
                }

                paid.setReturnedAt(messageDevolucion.getDevolucion().getFecha());

                invoicesApi.paid(Arrays.asList(paid), paramKey.get().getValor());
            }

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
