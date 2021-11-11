package es.gossan.mq.it.thirdparties.golix.listeners;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.listeners.ftth.ListenerBajaFtthAbonado;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("listenerBajaAbonadoGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBajaAbonadoGolix extends ListenerBajaFtthAbonado {

    @Autowired
    public ListenerBajaAbonadoGolix(

            @Qualifier("golixConnector") FtthAPIConnector ftthAPIConnector,

            @Qualifier("abonadoServiceLocatorImpl") AbonadoServiceLocator abonadoServiceLocator) {

        super(ftthAPIConnector, abonadoServiceLocator);
    }

    @Override
    protected boolean validate(AbonadosCCDTO abonado) throws DataRuleException {
        if (abonado.getCodProvision() == null || abonado.getCodProvision() != ProvisionEnum.GOLIX.getValue())
            return false;

        if (abonado.getAbonadoGolix() == null)
            throw new DataRuleException("El abonado no tiene configurado los parámetros para Golix");

        return abonado.getAbonadoGolix().isBprovide();
    }

    @Override
    protected void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        super.unsubscribeSuscription(abonado);

        try {
            AbonadosCCDTO abonadoModify = abonadosCCService.findByIdWithDependencies(abonado);
            abonadoModify.getAbonadoGolix().setBprovide(false);
            abonadoModify.setPropagateMQ(false);
            abonadosCCService.modify(abonadoModify);
        } catch (Exception e) {
            throw new DataErrorException(e);
        }
    }
}
