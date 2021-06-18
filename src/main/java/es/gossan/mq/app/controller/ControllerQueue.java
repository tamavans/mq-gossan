package es.gossan.mq.app.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.app.service.QueueMQService;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.core.exceptions.http.InternalErrorException;
import es.gossan.mq.core.exceptions.http.UnprocessableEntity;

@RestController
@RequestMapping("/api/queue")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ControllerQueue {

    private static Logger LOGGER = LogManager.getLogger(ControllerMessages.class);

    @Autowired
    private QueueMQService queueMQService;

    @Autowired
    private MessageMQService messageMQService;

    @RequestMapping(value = "/", method = RequestMethod.GET)
    public List<QueueMQDTO> findAll() {
        try {
            return queueMQService.findAll();
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @RequestMapping(value = "/status", method = RequestMethod.GET)
    public Map<String, Object> status() {
        Map<String, Object> status = new HashMap<>();
        try {
            MessageMQDTO filter = null;
            List<QueueMQDTO> list = queueMQService.findAll();
            status.put("Colas", list != null ? list.size() : 0);
            for (QueueMQDTO q : list) {

                Map<String, Object> detail = new HashMap<>();
                status.put(q.getName(), detail);
                detail.put("listener", q.getListeners());
                filter = new MessageMQDTO();
                filter.setQueue(q);
                filter.setStatus(StatusMessageMQ.ERROR);

                List<MessageMQDTO> messagesList = messageMQService.find(filter);
                detail.put("total_msg_err", messagesList != null ? messagesList.size() : 0);
                detail.put("msg_err", messagesList);

                filter.setStatus(StatusMessageMQ.NO_READ);
                messagesList = messageMQService.find(filter);
                detail.put("total_msg_unread", messagesList != null ? messagesList.size() : 0);
                detail.put("msg_unread", messagesList);
            }
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }

        return status;
    }
}
