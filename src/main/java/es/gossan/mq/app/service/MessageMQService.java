package es.gossan.mq.app.service;

import java.util.Date;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.mq.app.mapper.MessageMQMapper;
import es.gossan.mq.core.BasicServiceImpl;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

@Service("messageMQService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class MessageMQService extends BasicServiceImpl<MessageMQDTO, MessageMQMapper> {

    /**
     * 
     */
    private static final long serialVersionUID = -1127110453709202560L;

    @Autowired
    private QueueMQService queueMQService;

    @Autowired(required = true)
    public void setDao(MessageMQMapper messageMQDAO) {
        super.setDao(messageMQDAO);
    }

    @Override
    public void init() {
    }

    @Override
    public MessageMQDTO create(MessageMQDTO entity) throws RuleBusinessException, BusinessException {
        if (entity == null)
            throw new RuleBusinessException("El mensaje es obligatorio");

        if (StringUtils.isBlank(entity.getMessage())) {
            throw new RuleBusinessException("El mensaje del mensaje es obligatorio");
        }

        if (entity.getDateEx() != null && entity.getDateEx().before(new Date())) {
            throw new RuleBusinessException("La fecha de ejecución debe ser superior a la fecha actual");
        }

        if (entity.getQueue() == null || entity.getQueue().getId() == null) {
            throw new RuleBusinessException("No se indica la cola del mensaje");
        }

        QueueMQDTO cola = queueMQService.findById(entity.getQueue());
        if (cola != null && cola.getListeners() != null && !cola.getListeners().isEmpty()) {
            setUpCreate(entity);
            return super.create(entity);
        }
        return entity;
    }

    private void setUpCreate(MessageMQDTO entity) {
        entity.setDateIn(new Date());
        entity.setStatus(StatusMessageMQ.NO_READ);
    }

    @Override
    public MessageMQDTO modify(MessageMQDTO entity) throws RuleBusinessException, BusinessException {

        if (entity == null || entity.getId() == null)
            throw new RuleBusinessException("Es obligatorio indicar el id del mensaje");
        if (entity.getStatus() == null)
            throw new RuleBusinessException("Es obligatorio indicar el estado del mensaje");

        if (!StringUtils.isBlank(entity.getStatusDetail())) {
            entity.setStatusDetail(StringUtils.substring(entity.getStatusDetail(), 0, 999));
        }
        return super.modify(entity);
    }

    @Override
    public MessageMQDTO findById(MessageMQDTO dto) throws RuleBusinessException, BusinessException {
        if (dto == null || dto.getId() == null)
            throw new RuleBusinessException("Es obliagorio indicar el id del mensaje");
        return super.findById(dto);
    }
}
