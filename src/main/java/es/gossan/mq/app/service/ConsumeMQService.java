package es.gossan.mq.app.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import es.gossan.common.dto.mq.ListenerMQDTO;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

@Service("consumeMQService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class ConsumeMQService {

    private static Set<Long> running = Collections.synchronizedSet(new TreeSet<>());

    @Autowired
    private QueueMQService queueMQService;
    @Autowired
    private MessageMQService messageMQService;

    @Autowired
    private ApplicationContext applicationContext;

    public void consume(QueueMQDTO dto) throws RuleBusinessException, BusinessException {
        consumeQueueSync(queueMQService.findById(dto));
    }

    public void consume(List<QueueMQDTO> list) throws RuleBusinessException, BusinessException {
        if (list != null && !list.isEmpty())
            for (QueueMQDTO item : list)
                consumeQueueSync(queueMQService.findById(item));
    }

    public void consume() throws RuleBusinessException, BusinessException {
        List<QueueMQDTO> list = queueMQService.findAll();
        if (list != null && !list.isEmpty())
            for (QueueMQDTO item : list)
                consumeQueueSync(queueMQService.findById(item));
    }

    private void consumeQueueSync(QueueMQDTO queue) throws RuleBusinessException, BusinessException {
        if (running.add(queue.getId())) {
            try {
                consumeQueue(queue);
            } finally {
                running.remove(queue.getId());
            }
        }
    }

    private void consumeQueue(QueueMQDTO queue) throws RuleBusinessException, BusinessException {
        if (queue != null && queue.getListeners() != null && !queue.getListeners().isEmpty()) {
            MessageMQDTO filtro = new MessageMQDTO();
            filtro.setQueue(queue);
            filtro.setDateEx(new Date());
            filtro.setStatus(StatusMessageMQ.NO_READ);

            List<MessageMQDTO> messages = messageMQService.find(filtro);
            if (messages != null && !messages.isEmpty()) {
                ActionListener action;
                ErrorMQDTO errorAccion;
                List<ErrorMQDTO> errores;
                MessageMQDTO messageForListener;
                MessageMQDTO messageForRelaunch;

                for (MessageMQDTO message : messages) {
                    errores = new ArrayList<>();
                    messageForRelaunch = UtilsEnum.instance.clone(message);

                    for (ListenerMQDTO listenerName : queue.getListeners()) {
                        messageForListener = UtilsEnum.instance.clone(message);
                        action = getListenerByName(listenerName.getName());

                        if (action != null) {
                            try {
                                errorAccion = action.doAction(messageForListener);

                                if (errorAccion != null) {
                                    errores.add(errorAccion);
                                }
                            } catch (Exception ex) {
                                errores.add(ErrorMQBuilder.create.from(this.getClass(), ex));
                            }
                        } else {
                            errores.add(
                                    ErrorMQBuilder.create.from(this.getClass(), String.format("Listener %s no encontrado", listenerName.getName())));
                        }

                        messageForRelaunch.setRelaunch(messageForRelaunch.getRelaunch() || messageForListener.getRelaunch());

                        if (UtilsEnum.instance.compararFechas(messageForListener.getRelaunchDate(), messageForRelaunch.getRelaunchDate()) > 0) {
                            messageForRelaunch.setRelaunchDate(messageForListener.getRelaunchDate());
                        }
                    }

                    if (errores.isEmpty()) {
                        message.setStatus(StatusMessageMQ.READ);
                    } else {
                        message.setStatus(StatusMessageMQ.ERROR);
                        StringBuilder buildStringErrorMsg = new StringBuilder();
                        for (ErrorMQDTO err : errores) {
                            buildStringErrorMsg.append(String.format("listener [%s]: %s", err.getName(), err.getDetail())).append("\n");
                        }
                        message.setStatusDetail(buildStringErrorMsg.toString());
                    }

                    messageMQService.modify(message);

                    if (messageForRelaunch.getRelaunch()) {
                        messageForRelaunch.setId(null);
                        messageForRelaunch.setDateEx(messageForRelaunch.getRelaunchDate());
                        messageForRelaunch.setStatus(StatusMessageMQ.NO_READ);
                        messageForRelaunch.setStatusDetail(null);
                        messageForRelaunch.setCodEx(errores.isEmpty() ? 1 : messageForRelaunch.getCodEx() + 1);
                        messageMQService.create(messageForRelaunch);
                    }
                }
            }
        }
    }

    private ActionListener getListenerByName(String nameListener) {
        return (ActionListener) applicationContext.getBean(nameListener);
    }
}
