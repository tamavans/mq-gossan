package es.gossan.mq.it.thirdparties.masmovil.legacy.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.thirdparties.masmovil.legacy.actions.MasMovilAbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.masmovil.legacy.listeners.components.ListenerMasMovilLegacyAltaAbonadoComponent;

@Deprecated
@Component("listenerMasMovilLegacyAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMasMovilLegacyAltaAbonado extends ListenerMasMovilLegacyAltaAbonadoComponent implements ActionListener {

    @Autowired
    public ListenerMasMovilLegacyAltaAbonado(
            @Qualifier("masMovilLegacyAbonadoLocatorServiceRequiredOptionalImpl") MasMovilAbonadoServiceLocator masMovilAbonadoServiceLocator) {
        super(masMovilAbonadoServiceLocator);
    }

}
