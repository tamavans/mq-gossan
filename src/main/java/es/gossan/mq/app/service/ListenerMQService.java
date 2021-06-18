package es.gossan.mq.app.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.ListenerMQDTO;
import es.gossan.mq.app.mapper.ListenerMQMapper;
import es.gossan.mq.core.BasicServiceImpl;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

@Component("listenerMQService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMQService extends BasicServiceImpl<ListenerMQDTO, ListenerMQMapper> {

    /**
     * serial uid
     */
    private static final long serialVersionUID = -5862337137900848713L;

    public ListenerMQService() {
    }

    @Override
    @Autowired(required = true)
    public void setDao(ListenerMQMapper listenerMQDAO) {
        super.setDao(listenerMQDAO);
    }

    @Override
    public List<ListenerMQDTO> find(ListenerMQDTO entity) throws RuleBusinessException, BusinessException {
        if (entity == null || entity.getQueue() == null || entity.getQueue().getId() == null)
            throw new RuleBusinessException("Es obligatorio indicar cola");
        return super.find(entity);
    }
}
