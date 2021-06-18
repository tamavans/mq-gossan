package es.gossan.mq.core;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.mq.app.error.ErrorMQDTO;

public interface ActionListener {

    /**
     * 
     * @param message
     * @return
     */
    public ErrorMQDTO doAction(MessageMQDTO message);
}
