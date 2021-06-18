package es.gossan.mq.itx.personalize.avz.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzMasMovilRecepcionPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzMasMovilRecepcionPortabilidad extends ListenerAltaLineaPortabilidad {

    @Autowired
    public ListenerAvzMasMovilRecepcionPortabilidad(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("masMovilAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }

}
