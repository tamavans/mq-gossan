package es.gossan.mq.it.thirdparties.ptv.movil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ModificarLinea;
import es.gossan.mq.it.thirdparties.ptv.movil.listeners.components.ListenerPTVMovilCargosExtraComponent;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerPTVRestMovilCargosExtra")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVMovilCargosExtra extends ListenerPTVMovilCargosExtraComponent {

    @Autowired
    public ListenerPTVMovilCargosExtra(

            @Qualifier("pTVRestMovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoServiceLocatorCargoExtraImpl") AbonadoServiceLocator abonadoServiceLocator,

            @Qualifier("modificarLinea") ModificarLinea modificarLinea) {

        super(servicePhoneConnector, abonadoServiceLocator, modificarLinea);
    }

}
