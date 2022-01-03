package es.gossan.mq.it.thirdparties.golix.process.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.annotation.RequestScope;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.BusinessInternalException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

@Component("golixService")
@RequestScope
@Transactional(rollbackFor = BusinessInternalException.class, propagation = Propagation.REQUIRED)
public class GolixServiceImp implements GolixService {

    @Autowired
    @Qualifier("abonadoServiceLocatorImpl")
    private AbonadoServiceLocator abonadoServiceLocator;
    @Autowired
    private FtthAPIConnector golixConnector;
    @Autowired
    private AbonadosCCService abonadosCCService;

    @Override
    public void activateSuscription(long codAbonado) throws RuleBusinessException, BusinessException {
        try {
            golixConnector.activateSuscription(configureAbonado(codAbonado));
        } catch (DataRuleException | DataErrorException ex) {
            throw new BusinessException(ex.getMessage(), ex);
        }
    }

    @Override
    public void deactivateSuscription(long codAbonado) throws RuleBusinessException, BusinessException {
        try {
            golixConnector.deactivateSuscription(configureAbonado(codAbonado));
        } catch (DataRuleException | DataErrorException ex) {
            throw new BusinessException(ex.getMessage(), ex);
        }
    }

    private AbonadosCCDTO configureAbonado(long codAbonado) throws DataRuleException, DataErrorException {
        AbonadosCCDTO abonado = abonadosCCService.findById(new AbonadosCCDTO(codAbonado));

        if (abonado == null)
            throw new DataErrorException("No existe el abonado");

        if (abonado.getSubscribersChild() == null)
            abonado.setSubscribersChild(abonadosCCService.getChilds(abonado));

        if (abonado.getSubscribersChild() != null) {
            for (AbonadosCCDTO abonadoLoop : abonado.getSubscribersChild()) {
                if (abonadoLoop.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {
                    abonadoLoop.setAbonadoGolixVoip(abonadosCCService.findById(abonadoLoop).getAbonadoGolixVoip());
                }
            }
        }

        abonado.setServicios(abonadoServiceLocator.acquireServices(abonado));

        /*
         * Asocio a todos los servicios contratado el abonado, en alguna ocasión es necesario tener información sobre el abonado al operar con los
         * servicios contratado.
         */
        for (AbonadoServicioCCDTO abonadoServicioLoop : abonado.getServicios()) {
            abonadoServicioLoop.setAbonado(abonado);
        }

        return abonado;
    }

}
