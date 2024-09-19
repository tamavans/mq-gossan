package es.gossan.mq.it.thirdparties.ptv.zapi.listeners;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.PostConstruct;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.ErrorManager;
import es.gossan.mq.core.MessageTransform;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

@Component("listenerPTVZapiUnsubscribe")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVZapiUnsubscribe implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerPTVZapiUnsubscribe.class);

    @Autowired
    private AbonadosCCService abonadosCCService;
    @Autowired
    private AbonadosAtributosCCService abonadosAtributosCCService;
    @Autowired
    private TVAPIService tvAPIService;
    @Autowired
    protected GSParamService gsParamService;
    @Autowired
    private ErrorManager errorManager;

    @PostConstruct
    public void ini() throws DataErrorException {
        Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION + "_PTV_ZAPI");

        if (email.isPresent()) {
            errorManager.setNotificationEmail(email.get().getValor());
        }
    }

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;
        AbonadosCCDTO subscriber = null;

        Map<String, ?> values = MessageTransform.instance.toMap(message);
        try {
            Long codAbonado = ((Number) values.get(ConstantesMQ.AttributesJSON.COD_ABONADO)).longValue();

            subscriber = abonadosCCService.getMinimalById(new AbonadosCCDTO(codAbonado));

            if (subscriber.getFecBaja() != null) {
                List<AbonadoAtributoCCDTO> attrs = abonadosAtributosCCService.find(new AbonadoAtributoCCDTO(new AbonadosCCDTO(codAbonado)));
                subscriber.setAtributos(attrs);

                Optional<String> userSubscriber = subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE);

                if (userSubscriber.isPresent()) {
                    tvAPIService.unsuscribeServices(subscriber);
                    abonadosAtributosCCService
                            .delete(new AbonadoAtributoCCDTO(subscriber, new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE)));
                    abonadosAtributosCCService.delete(new AbonadoAtributoCCDTO(subscriber, new AtributosDTO(Constantes.Atributos.TV.ZAPI_PASSWD)));
                    abonadosAtributosCCService.delete(new AbonadoAtributoCCDTO(subscriber, new AtributosDTO(Constantes.Atributos.TV.ZAPI_USER)));

                    Optional<String> setTopBox = subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX);
                    if (setTopBox.isPresent())
                        abonadosAtributosCCService
                                .delete(new AbonadoAtributoCCDTO(subscriber, new AtributosDTO(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX)));
                }
            }

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            errorManagerDto.setCodCliente(subscriber.getCliente().getId());
            errorManagerDto.setCodCliente(subscriber.getId());

            errorManager.trySuccess(message, errorManagerDto, this.getClass().getName());
        } catch (Exception ex) {
            if (LOGGER.isErrorEnabled())
                LOGGER.error(ex.getMessage(), ex);

            error = ErrorMQBuilder.create.from(this.getClass(), ex);

            ErrorManager.Dto errorManagerDto = new ErrorManager.Dto();

            if (subscriber != null) {
                if (subscriber.getCliente() != null && subscriber.getCliente().getId() != null) {
                    errorManagerDto.setCodCliente(subscriber.getCliente().getId());
                }

                errorManagerDto.setTxtTerminal(subscriber.getTxtTerminal());
            }

            errorManager.tryError(message, errorManagerDto, this.getClass().getName(), ex.getMessage());
        }

        return error;
    }

}
