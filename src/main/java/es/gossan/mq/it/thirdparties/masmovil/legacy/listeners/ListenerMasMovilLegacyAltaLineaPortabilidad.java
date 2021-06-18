package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilPostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components.ListenerMasMovilLegacyAltaLineaPortabilidadComponent;

@Deprecated
@Component("listenerMasMovilLegacyAltaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMasMovilLegacyAltaLineaPortabilidad extends ListenerMasMovilLegacyAltaLineaPortabilidadComponent {

    @Autowired
    public ListenerMasMovilLegacyAltaLineaPortabilidad(
            @Qualifier("masMovilLegacyPostCreateLineAbonadoImpl") MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction) {
        super(masMovilPostCreateLineAbonadoAction);
    }

}
