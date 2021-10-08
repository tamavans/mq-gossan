package es.gossan.mq.it.thirdparties.actions;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("modificarLinea")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ModificarLineaImpl implements ModificarLinea {

    @Override
    public void actualizar(PhoneAPIConnector servicePhoneConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException {
        servicePhoneConnector.updateLine(cliente, abonado);
    }
}
