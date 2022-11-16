package es.gossan.mq.itx.personalize.global.masmovil.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.masmovil.listeners.components.ListenerMasMovilAltaAbonadoComponents;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerGlobalMasMovilAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerGlobalMasMovilAltaAbonado extends ListenerMasMovilAltaAbonadoComponents {

    @Autowired
    public ListenerGlobalMasMovilAltaAbonado(

            @Qualifier("masmovilConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            AltaLineaPortabilidad altaLineaMovilMasMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilMasMovilPortabilidad);
    }

    @Override
    protected ClienteCCDTO configureCliente(Long codCliente) throws DataRuleException, DataErrorException {
        ClienteCCDTO cliente = super.configureCliente(codCliente);

        cliente.setTxtEmail("infoportas@avanzafibra.com");

        return cliente;
    }
}
