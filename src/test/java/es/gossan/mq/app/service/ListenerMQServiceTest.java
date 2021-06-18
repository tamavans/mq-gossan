package es.gossan.mq.app.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Lazy;
import org.springframework.util.Assert;

import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.ListenerMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.core.BasicMQTest;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@SpringBootTest
public class ListenerMQServiceTest extends BasicMQTest {

    @Autowired
    @Lazy
    private ListenerMQService listenerMQService;

    @Test
    public void findValidation() {
        assertThrows(RuleBusinessException.class, () -> {
            listenerMQService.find(null);
        });

        assertThrows(RuleBusinessException.class, () -> {
            listenerMQService.find(new ListenerMQDTO());
        });
    }

    @Test
    public void find() throws DataRuleException, DataErrorException, RuleBusinessException, BusinessException {
        List<ListenerMQDTO> list = listenerMQService.find(new ListenerMQDTO(new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        assertNotNull(list);
        Assert.notEmpty(list, "No devuelve resultados");
        list.parallelStream().forEach(listener -> {
            assertNotNull(listener.getQueue());
            assertNotNull(listener.getQueue().getId());
            assertNotNull(listener.getName());
        });
    }

}
