package es.gossan.mq.it.thirdparties.golix.process.service;

import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

public interface GolixService {

    void activateSuscription(long codAbonado) throws RuleBusinessException, BusinessException;

    void deactivateSuscription(long codAbonado) throws RuleBusinessException, BusinessException;

}
