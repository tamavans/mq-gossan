package es.gossan.mq.it.thirdparties.ptv.movil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.ptv.movil.listeners.components.ListenerPTVMovilAltaAbonadoComponent;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerPTVMovilAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerPTVMovilAltaAbonado extends ListenerPTVMovilAltaAbonadoComponent {

    @Autowired
    public ListenerPTVMovilAltaAbonado(

            @Qualifier("pTVRestMovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator,

            @Qualifier("altaLineaMovilNueva") AltaLineaNueva altaLineaMovilNueva,

            @Qualifier("altaLineaMovilPortabilidadPTV") AltaLineaPortabilidad altaLineaMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }
}
