package es.gossan.mq.app.controller;

import java.util.List;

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

import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.app.service.ConsumeMQService;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.core.exceptions.http.InternalErrorException;
import es.gossan.mq.core.exceptions.http.UnprocessableEntity;

@RestController
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@RequestMapping("/api/consume")
public class ControllerConsume {

    private static Logger LOGGER = LogManager.getLogger(ControllerConsume.class);

    @Autowired
    private ConsumeMQService consumeMQService;

    @RequestMapping(path = "/{id}", method = RequestMethod.POST)
    public void consume(@PathVariable long id) {
        try {
            consumeMQService.consume(new QueueMQDTO(id));
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }

    @RequestMapping(path = "/", method = RequestMethod.POST)
    public void consume(@RequestBody List<QueueMQDTO> list) {
        try {
            consumeMQService.consume(list);
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }

    }

    @RequestMapping(path = "/all", method = RequestMethod.POST)
    public void consume() {
        try {
            consumeMQService.consume();
        } catch (RuleBusinessException re) {
            throw new UnprocessableEntity(re.getMessage());
        } catch (BusinessException ex) {
            LOGGER.error(ex.getMessage(), ex);
            throw new InternalErrorException();
        }
    }
}
