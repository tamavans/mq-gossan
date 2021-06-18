package es.gossan.mq.it.thirdparties.opencable.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.AltaLineaNueva;
import es.gossan.mq.it.thirdparties.actions.AltaLineaPortabilidad;
import es.gossan.mq.it.thirdparties.listeners.ListenerAltaAbonado;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("listenerOpencableAltaAbonado")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerOpencableAltaAbonado extends ListenerAltaAbonado {

    @Autowired
    public ListenerOpencableAltaAbonado(

            @Qualifier("opencableConnector") PhoneAPIConnector servicePhoneConnector,

            @Qualifier("abonadoLocatorServiceRequiredOptionalImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaLineaNueva altaLineaMovilNueva,

            @Qualifier("altaLineaMovilPortabilidadOpencable") AltaLineaPortabilidad altaLineaMovilPortabilidad) {

        super(servicePhoneConnector, abonadoServiceLocator, altaLineaMovilNueva, altaLineaMovilPortabilidad);
    }

    @Override
    protected String addCustomer(ClienteCCDTO customer) throws DataRuleException, DataErrorException {
        return super.addCustomer(customer, Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID);
    }
}
