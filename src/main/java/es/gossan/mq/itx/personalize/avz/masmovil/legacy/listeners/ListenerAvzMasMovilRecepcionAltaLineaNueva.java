package es.gossan.mq.itx.personalize.avz.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaLineaNuevaComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilLegacyRecepcionAltaLineaNueva")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Deprecated
public class ListenerAvzMasMovilRecepcionAltaLineaNueva extends ListenerMasMovilAltaLineaNuevaComponents {

    @Autowired
    public ListenerAvzMasMovilRecepcionAltaLineaNueva(

            @Qualifier("masMovilLegacyConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

}
