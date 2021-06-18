package es.gossan.mq.it.thirdparties.finetwork.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerFinetworkAltaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerFinetworkAltaLineaPortabilidad extends ListenerAltaLineaPortabilidad {

    @Autowired
    public ListenerFinetworkAltaLineaPortabilidad(

            @Qualifier("finetworkConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("postCreateLineAbonadoImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

}
