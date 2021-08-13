package es.gossan.mq.it.thirdparties.ptv.ftth.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ftth.AltaFtthNueva;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaFtthAbonadoPTV")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaFtthAbonadoPTV extends ListenerAltaFtthAbonado {

    @Autowired
    public ListenerAltaFtthAbonadoPTV(

            @Qualifier("pTVFtthConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoLocatorServiceRequiredOptionalImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaFtthNueva altaFtthNueva) {

        super(ftthAPIConnector, abonadoServiceLocator, altaFtthNueva);
    }

    @Override
    protected void addCustomer(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        // No hacemos nada, el PTV el customer es el cliente
    }
}
