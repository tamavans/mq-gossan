package es.gossan.mq.it.thirdparties.golix.listeners;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.actions.ftth.AltaFtthNueva;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerAltaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerAltaAbonadoGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerAltaAbonadoGolix extends ListenerAltaFtthAbonado {

    @Autowired
    public ListenerAltaAbonadoGolix(

            @Qualifier("golixConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoLocatorServiceRequiredOptionalImpl") AbonadoServiceLocator abonadoServiceLocator,

            AltaFtthNueva altaFtthNuevaGolix) {

        super(ftthAPIConnector, abonadoServiceLocator, altaFtthNuevaGolix);
    }

    @Override
    protected void addCustomer(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        Optional<String> optionalCustomerId = serviceFtthConnector.getCustomerId(abonado);

        if (!optionalCustomerId.isPresent()) {
            serviceFtthConnector.createCustomer(abonado);
        }
    }

    @Override
    protected void addCustomer(ClienteCCDTO cliente) throws DataRuleException, DataErrorException {
        // No hacemos nada, en Golix el customer es el abonado
    }

    @Override
    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        if (abonado.getCodProvision() == null || abonado.getCodProvision() != ProvisionEnum.GOLIX.getValue())
            return false;

        if (abonado.getAbonadoGolix() == null)
            throw new DataRuleException("El abonado no tiene configurado los parámetros para Golix");

        return abonado.getAbonadoGolix().getProcessStatus() == null;
    }

    @Override
    protected void crearMensajeEnColaDeAlta(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException {
        // No hacemos nada, en golix como sólo hemos realizado la reserva no hay nada que verificar
    }
}
