package es.gossan.mq.itx.personalize.avz.masmovil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaLineaPortabilidadComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilRecepcionPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzMasMovilRecepcionPortabilidad extends ListenerMasMovilAltaLineaPortabilidadComponents {

    @Autowired
    public ListenerAvzMasMovilRecepcionPortabilidad(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }
}
