package es.gossan.mq.app.mapper;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.ListenerMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.core.BaseMapperInterface;

@Component("listenerMQDAO")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerMQMapper implements BaseMapperInterface<ListenerMQDTO> {

    // SQL AREA
    private static final String FIND_BY_QUEUE = "SELECT QUEUE, NAME, PRIORITY FROM MQ_LISTENER WHERE QUEUE =  ? ORDER BY PRIORITY";

    private static final RowMapper<ListenerMQDTO> MAP_LIST_RESULT = (rs, index) -> {
        ListenerMQDTO listener = new ListenerMQDTO();
        listener.setQueue(new QueueMQDTO());
        listener.getQueue().setId(rs.getLong("QUEUE"));
        listener.setName(rs.getString("NAME"));
        listener.setPriority(rs.getInt("PRIORITY"));
        if (rs.wasNull())
            listener.setPriority(null);
        return listener;
    };

    // DEPENDECIES
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public List<ListenerMQDTO> find(ListenerMQDTO listener) throws DataAccessException {
        return jdbcTemplate.query(FIND_BY_QUEUE, new Object[] { listener.getQueue().getId() }, MAP_LIST_RESULT);
    }

    @Override
    public ListenerMQDTO getById(ListenerMQDTO dto) throws DataAccessException {
        return null;
    }

    @Override
    public ListenerMQDTO save(ListenerMQDTO dto) throws DataAccessException {
        return null;
    }

    @Override
    public void update(ListenerMQDTO dto) throws DataAccessException {
    }

    @Override
    public void delete(ListenerMQDTO dto) throws DataAccessException {
    }

    @Override
    public List<ListenerMQDTO> getAll() throws DataAccessException {
        return null;
    }

}
