package es.gossan.mq.app.controller;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import es.gossan.common.dto.app.ge.query.QueryActionsDataGEDTO;
import es.gossan.common.dto.app.it.ErrorDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.mq.app.service.MessageMQService;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.core.exceptions.http.InternalErrorException;
import es.gossan.mq.core.exceptions.http.UnprocessableEntity;

@RestController
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@RequestMapping("/api/message")
public class ControllerMessages {

    private static Logger LOGGER = LogManager.getLogger(ControllerMessages.class);

    @Autowired
    private MessageMQService messageMQService;

    @RequestMapping(path = "/", method = RequestMethod.POST)
    public void addMessage(@RequestBody MessageMQDTO messages) {
        try {
            messageMQService.create(messages);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @RequestMapping(path = "/reactive/{id}", method = RequestMethod.PUT)
    public void reactive(@PathVariable Long id) {
        try {
            MessageMQDTO message = new MessageMQDTO();
            message.setId(id);
            message.setStatus(StatusMessageMQ.NO_READ);
            messageMQService.modify(message);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @RequestMapping(path = "/reactivateFromQuerie", method = RequestMethod.PUT)
    public ErrorDTO reactivateFromQuerie(@RequestBody QueryActionsDataGEDTO body) {
        try {
            ErrorDTO err = new ErrorDTO();

            for (Map<String, String> row : body.getData()) {

                if (row.containsKey("REFERENCIA")) {
                    MessageMQDTO message = new MessageMQDTO();
                    message.setId(Long.parseLong(row.get("REFERENCIA")));
                    message.setStatus(StatusMessageMQ.NO_READ);
                    messageMQService.modify(message);
                    err.addMessage("Reactivado mensaje: " + row.get("REFERENCIA"));
                } else {
                    err.addMessage("No se ha encontrado la clave REFERENCIA");
                }
            }

            return err;
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @RequestMapping(path = "/{id}", method = RequestMethod.DELETE)
    public void deleteMessage(@PathVariable Long id) {
        try {
            MessageMQDTO message = new MessageMQDTO();
            message.setId(id);
            messageMQService.delete(message);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

}
