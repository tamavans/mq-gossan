package es.gossan.mq.it.thirdparties.actions;

import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

@Component("altaLineaPortabilidad")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AltaLineaPortabilidadImpl implements AltaLineaPortabilidad {

    @Override
    public Optional<String> crear(PhoneAPIConnector servicePhoneConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException, RelaunchMessageException {

        validarPortabilidad(abonado.getAttributeMap());

        return servicePhoneConnector.createPortLine(cliente, abonado);
    }

    protected void validarPortabilidad(Map<Long, String> attributes) throws DataRuleException {
        // Por defecto no establecemos ninguna validación
    }
}
