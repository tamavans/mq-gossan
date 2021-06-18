package es.gossan.mq.app.service;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Lazy;
import org.springframework.util.Assert;

import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.core.BasicMQTest;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.BusinessInternalException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

@SpringBootTest
public class QueueMQServiceTest extends BasicMQTest {

    @Autowired
    @Lazy
    private QueueMQService queueMQService;

    @Test
    public void searchByIdRequiredField() {

        QueueMQDTO queue = null;
        try {
            queue = queueMQService.findById(null);
        } catch (RuleBusinessException re) {
            Assert.isNull(queue, re.getMessage());
        } catch (BusinessException be) {
            Assert.notNull(queue, be.getMessage());
        }

        try {
            queue = queueMQService.findById(new QueueMQDTO());
        } catch (RuleBusinessException re) {
            Assert.isNull(queue, re.getMessage());
        } catch (BusinessException be) {
            Assert.notNull(queue, be.getMessage());
        }

    }

    @Test
    public void searchById() throws BusinessInternalException {
        QueueMQDTO queue = null;
        queue = queueMQService.findById(new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));
        Assert.notNull(queue, "No recupera la cola");
        Assert.notNull(queue.getId(), "No recupera el campo id");
        Assert.isTrue(!StringUtils.isBlank(queue.getName()), "No recupera el nombre de la cola");

    }
}
