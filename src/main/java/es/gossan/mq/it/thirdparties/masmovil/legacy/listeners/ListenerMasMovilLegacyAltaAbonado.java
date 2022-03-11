package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaAbonadoComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Deprecated
@Component("listenerMasMovilLegacyAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMasMovilLegacyAltaAbonado extends ListenerMasMovilAltaAbonadoComponents {

    @Autowired
    public ListenerMasMovilLegacyAltaAbonado(

            @Qualifier("masMovilLegacyConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            AltaLineaPortabilidad altaLineaMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }
}