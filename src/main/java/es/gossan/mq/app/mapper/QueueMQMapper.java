package es.gossan.mq.app.mapper;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.core.BaseMapperInterface;

@Component("queueMQDAO")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class QueueMQMapper implements BaseMapperInterface<QueueMQDTO> {

    // SQL AREA
    private static final String FIND_BY_ID = "SELECT ID,NAME,LATENCY FROM MQ_QUEUES WHERE ID =  ? ";
    private static final String FIND_ALL = "SELECT ID,NAME,LATENCY FROM MQ_QUEUES ";

    // MAPPERS
    private static final ResultSetExtractor<QueueMQDTO> MAP_SINGLE_RESULT = (rs) -> {
        QueueMQDTO queue = null;
        if (rs.next()) {
            queue = new QueueMQDTO();
            queue.setId(rs.getLong("ID"));
            queue.setName(rs.getString("NAME"));
            queue.setLatency(rs.getLong("LATENCY"));
            if (rs.wasNull())
                queue.setLatency(null);
        }
        return queue;
    };

    private static final RowMapper<QueueMQDTO> MAP_LIST_RESULT = (rs, index) -> {
        QueueMQDTO queue = new QueueMQDTO();
        queue.setId(rs.getLong("ID"));
        queue.setName(rs.getString("NAME"));
        queue.setLatency(rs.getLong("LATENCY"));
        if (rs.wasNull())
            queue.setLatency(null);
        return queue;
    };

    // DEPENDECIES
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // METHODS
    @Override
    public QueueMQDTO getById(QueueMQDTO dto) throws DataAccessException {
        return jdbcTemplate.query(FIND_BY_ID, new Object[] { dto.getId() }, MAP_SINGLE_RESULT);
    }

    @Override
    public QueueMQDTO save(QueueMQDTO dto) throws DataAccessException {
        return null;
    }

    @Override
    public void update(QueueMQDTO dto) throws DataAccessException {
    }

    @Override
    public void delete(QueueMQDTO dto) throws DataAccessException {
    }

    @Override
    public List<QueueMQDTO> getAll() throws DataAccessException {
        return jdbcTemplate.query(FIND_ALL, MAP_LIST_RESULT);
    }

    @Override
    public List<QueueMQDTO> find(QueueMQDTO criteria) throws DataAccessException {
        return null;
    }

}
