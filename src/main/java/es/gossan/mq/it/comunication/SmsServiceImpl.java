package es.gossan.mq.it.comunication;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.sms.SMSDTO;
import es.gossan.common.dto.core.BasicDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("smsService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class SmsServiceImpl extends AdapterBeGossanRestService<BasicDTO> implements SmsService {

    /**
     * 
     */
    private static final long serialVersionUID = -1558387647418533499L;

    public SmsServiceImpl() {
        super(BEURI.SYSTEM.CONTROLLER_SMS, BasicDTO.class, BasicDTO[].class);
    }

    @Override
    public void enviar(SMSDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/enviar").toString();
            restTemplate.postForEntity(urlRequest, new HttpEntity<SMSDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

}
