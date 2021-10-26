package es.gossan.mq.itx.personalize.avz.ptv.movil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.PostCreateLineAbonadoAction;
import es.gossan.mq.it.thirdparties.ptv.movil.listeners.components.ListenerPTVMovilAltaLineaPortabilidadComponent;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerAvzPTVMovilAltaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAvzPTVMovilAltaLineaPortabilidad extends ListenerPTVMovilAltaLineaPortabilidadComponent {

    @Autowired
    public ListenerAvzPTVMovilAltaLineaPortabilidad(

            @Qualifier("pTVRestMovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("pTVAvzPostCreateLineAbonadoActionImpl") PostCreateLineAbonadoAction postCreateLineAbonadoAction) {
        super(servicePhoneConnector, postCreateLineAbonadoAction);
    }
}
