package es.gossan.mq.app.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.ListenerMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.app.mapper.QueueMQMapper;
import es.gossan.mq.core.BasicServiceImpl;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

@Component("queueMQService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class QueueMQService extends BasicServiceImpl<QueueMQDTO, QueueMQMapper> {

    /**
     * serial uid
     */
    private static final long serialVersionUID = 3003185335831906382L;

    @Autowired
    private ListenerMQService listenerMQService;

    public QueueMQService() {
    }

    @Override
    @Autowired(required = true)
    public void setDao(QueueMQMapper queueMQDAO) {
        super.setDao(queueMQDAO);
    }

    @Override
    public QueueMQDTO findById(QueueMQDTO dto) throws RuleBusinessException, BusinessException {
        if (dto == null || dto.getId() == null)
            throw new RuleBusinessException("Es obligatorio indicar un id");
        QueueMQDTO entity = super.findById(dto);
        if (entity != null) {
            entity.setListeners(listenerMQService.find(new ListenerMQDTO(entity)));
        }
        return entity;
    }

    @Override
    public List<QueueMQDTO> findAll() throws RuleBusinessException, BusinessException {
        List<QueueMQDTO> queues = super.findAll();
        if (queues != null && !queues.isEmpty())
            for (QueueMQDTO item : queues)
                item.setListeners(listenerMQService.find(new ListenerMQDTO(item)));
        return queues;
    }
}
