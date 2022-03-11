package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaLineaPortabilidadComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Deprecated
@Component("listenerMasMovilLegacyAltaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMasMovilLegacyAltaLineaPortabilidad extends ListenerMasMovilAltaLineaPortabilidadComponents {

    @Autowired
    public ListenerMasMovilLegacyAltaLineaPortabilidad(

            @Qualifier("masMovilLegacyConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("postCreateLineAbonadoImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }
}
