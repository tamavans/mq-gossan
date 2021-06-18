package es.gossan.mq.it.thirdparties.opencable.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaNueva;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerOpencableAltaLineaNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerOpencableAltaLineaNueva extends ListenerAltaLineaNueva {

    @Autowired
    public ListenerOpencableAltaLineaNueva(

            @Qualifier("opencableConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("postCreateLineAbonadoImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

}
