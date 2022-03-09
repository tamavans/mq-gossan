package es.gossan.mq.it.thirdparties.masmovil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaLineaNuevaComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerMasMovilAltaLineaNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMasMovilAltaLineaNueva extends ListenerMasMovilAltaLineaNuevaComponents {

    @Autowired
    public ListenerMasMovilAltaLineaNueva(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("postCreateLineAbonadoImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }
}
