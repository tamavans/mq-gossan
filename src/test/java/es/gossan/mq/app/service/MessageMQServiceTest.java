package es.gossan.mq.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Lazy;

import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.mq.core.BasicMQTest;
import es.gossan.mq.core.exceptions.BusinessInternalException;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import io.jsonwebtoken.lang.Assert;

@SpringBootTest
public class MessageMQServiceTest extends BasicMQTest {

    @Autowired
    @Lazy
    private MessageMQService messageMQService;

    @Test
    @Order(1)
    public void saveValidation() {

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(null);
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(new MessageMQDTO());
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(new MessageMQDTO("{}", null));
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(new MessageMQDTO(null, new QueueMQDTO()));
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(new MessageMQDTO(null, new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(new MessageMQDTO("", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.create(
                    new MessageMQDTO("{}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO), new Date(System.currentTimeMillis() - 10000 * 60)));
        });
    }

    @Test
    @Order(2)
    public void modifyValidation() {

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.modify(null);
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.modify(new MessageMQDTO());
        });

        assertThrows(RuleBusinessException.class, () -> {
            MessageMQDTO message = new MessageMQDTO();
            message.setId(3l);
            messageMQService.modify(message);
        });

        assertThrows(RuleBusinessException.class, () -> {
            MessageMQDTO message = new MessageMQDTO();
            message.setStatus(StatusMessageMQ.READ);
            messageMQService.modify(message);
        });

        assertThrows(RuleBusinessException.class, () -> {
            MessageMQDTO message = new MessageMQDTO();
            message.setId(3l);
            message.setStatusDetail("Status detail");
            messageMQService.modify(message);
        });
    }

    @Test
    @Order(3)
    public void findByIdValidation() {

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.findById(null);
        });

        assertThrows(RuleBusinessException.class, () -> {
            messageMQService.findById(new MessageMQDTO());
        });
    }

    @Test
    @Order(4)
    public void save() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        assertNotNull(message);
        assertNotNull(message.getId());
        message = messageMQService.findById(message);
        assertNotNull(message.getStatus());
        assertEquals(StatusMessageMQ.NO_READ, message.getStatus());

        message = messageMQService.create(
                new MessageMQDTO("{}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO), new Date(System.currentTimeMillis() + 1000 * 60 * 60)));
        assertNotNull(message);
        assertNotNull(message.getId());
        message = messageMQService.findById(message);
        assertNotNull(message.getDateEx());

    }

    @Test
    @Order(5)
    public void delete() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        assertNotNull(message);
        assertNotNull(message.getId());

        messageMQService.delete(message);
        message = messageMQService.findById(message);
        assertNull(message);
    }

    @Test
    @Order(6)
    public void modify() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        assertNotNull(message);
        assertNotNull(message.getId());

        message.setStatus(StatusMessageMQ.READ);
        message = messageMQService.modify(message);
        message = messageMQService.findById(message);
        assertNotNull(message);
        assertNotNull(message.getStatus());
        assertEquals(message.getStatus(), StatusMessageMQ.READ);

        message.setStatus(StatusMessageMQ.ERROR);
        message.setStatusDetail("Error!!");
        message = messageMQService.modify(message);
        assertNotNull(message);
        assertNotNull(message.getStatus());
        assertNotNull(message.getStatusDetail());
        assertEquals(message.getStatus(), StatusMessageMQ.ERROR);

        messageMQService.delete(message);
    }

    @Test
    @Order(7)
    public void findById() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        message = messageMQService.findById(message);
        assertNotNull(message);
        assertNotNull(message.getId());
        assertNotNull(message.getQueue());
        assertNotNull(message.getQueue().getId());
        assertNotNull(message.getMessage());
        assertNotNull(message.getStatus());
    }

    @Test
    @Order(8)
    public void findAll() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO)));
        List<MessageMQDTO> list = messageMQService.findAll();
        assertNotNull(list);
        Assert.notEmpty(list);
        list.parallelStream().forEach(m -> {
            assertNotNull(m.getId());
            assertNotNull(m.getMessage());
            assertNotNull(m.getQueue());
            assertNotNull(m.getQueue().getId());
            assertNotNull(m.getStatus());
        });
        messageMQService.delete(message);
    }

    @Test
    @Order(9)
    public void find() throws BusinessInternalException {
        MessageMQDTO message = messageMQService.create(new MessageMQDTO("{\"codAbonado\":123}", new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO),
                new Date(System.currentTimeMillis() + 1000 * 60 * 60)));
        // si no pasamos parametros hace la busqueda de todo
        List<MessageMQDTO> listAll = messageMQService.findAll();
        List<MessageMQDTO> list = messageMQService.find(new MessageMQDTO());
        assertNotNull(list);
        Assert.notEmpty(list);
        assertEquals(listAll.size(), list.size());

        // si no pasamos parametros hace la busqueda de todo
        list = messageMQService.find(new MessageMQDTO());
        assertNotNull(list);
        Assert.notEmpty(list);
        assertEquals(listAll.size(), list.size());

        // buscar por estado
        MessageMQDTO filtro = new MessageMQDTO();
        filtro.setStatus(StatusMessageMQ.NO_READ);
        list = messageMQService.find(filtro);
        assertNotNull(list);
        Assert.notEmpty(list);
        list.parallelStream().forEach(m -> {
            assertTrue(StatusMessageMQ.NO_READ.equals(m.getStatus()));
        });

        // buscar por cola
        new MessageMQDTO();
        filtro.setQueue(new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));
        list = messageMQService.find(filtro);
        assertNotNull(list);
        Assert.notEmpty(list);
        list.parallelStream().forEach(m -> {
            assertTrue(m.getQueue().getId().equals(ConstantesMQ.Queues.CREAR_ABONADO));
        });

        // buscar por fecha de ejecución
        new MessageMQDTO();
        filtro.setDateEx(new Date());
        list = messageMQService.find(filtro);
        assertNotNull(list);
        Assert.notEmpty(list);
        assertTrue(list.parallelStream().filter(m -> m.getDateEx() != null).count() > 0);

        // borramos el registro de prueba
        messageMQService.delete(message);

    }
}
