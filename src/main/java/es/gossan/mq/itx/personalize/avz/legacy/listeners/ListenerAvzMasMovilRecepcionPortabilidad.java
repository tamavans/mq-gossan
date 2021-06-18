package es.gossan.mq.itx.personalize.avz.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilPostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components.ListenerMasMovilLegacyAltaLineaPortabilidadComponent;

@Component("listenerAvzMasMovilLegacyRecepcionPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class ListenerAvzMasMovilRecepcionPortabilidad extends ListenerMasMovilLegacyAltaLineaPortabilidadComponent {

    @Autowired
    public ListenerAvzMasMovilRecepcionPortabilidad(
            @Qualifier("masMovilLegacyAvzPostCreateLineAbonadoActionImpl") MasMovilPostCreateLineAbonadoAction masMovilPostCreateLineAbonadoAction) {
        super(masMovilPostCreateLineAbonadoAction);
    }

}
