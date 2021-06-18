package es.gossan.mq.it.comunication;

import es.gossan.common.dto.app.cc.sms.SMSDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface SmsService {

    void enviar(SMSDTO dto) throws DataRuleException, DataErrorException;

}
