package es.gossan.mq.itx.personalize.avz.process.service;

import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

public interface AvanzaService {

    void controlImpagosGolix(int diasAntiguedad, int diasLimite) throws RuleBusinessException, BusinessException;

}
