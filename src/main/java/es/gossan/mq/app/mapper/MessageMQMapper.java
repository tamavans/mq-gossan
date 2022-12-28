package es.gossan.mq.app.mapper;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.dto.mq.StatusMessageMQ;
import es.gossan.mq.config.db.SQLToken;
import es.gossan.mq.core.BaseMapperInterface;

@Component("messageMQDAO")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class MessageMQMapper implements BaseMapperInterface<MessageMQDTO> {

    // SQL AREA

    // SQL AREA
    private static final String FIND_BY_ID = " SELECT ID,QUEUE,MESSAGE,STATUS,DATE_IN,DATE_EX,COD_EX FROM MQ_MESSAGES WHERE ID =  ? ";
    private static final String FIND = " SELECT ID,QUEUE,MESSAGE,STATUS,DATE_IN,DATE_EX,COD_EX FROM MQ_MESSAGES M ";
    private static final String DELETE = " DELETE FROM MQ_MESSAGES WHERE ID = ? ";
    private static final String SEQUENCE = " SELECT MQ_SEQ_MESSAGES.nextVal from dual";
    private static final String INSERT = " INSERT INTO MQ_MESSAGES (ID,QUEUE,MESSAGE,STATUS,DATE_IN,DATE_EX,COD_EX) " //
            + " VALUES ( " // VALUES
            + " ? " // ID
            + " ,? " // QUEUE
            + " ,? " // MESSAGE
            + " ,? " // STATE
            + " ,? " // DATE_IN
            + " ,? " // DATE_EX
            + " ,? " // COD_EX
            + " ) ";

    private static final String UPDATE = " UPDATE MQ_MESSAGES " + " SET STATUS = ? " //
            + " ,STATUS_DETAIL = ? " //
            + " ,DATE_UP = SYSDATE" + " WHERE ID = ? ";

    // MAPPERS
    private static final ResultSetExtractor<MessageMQDTO> MAP_SINGLE_RESULT = (rs) -> {
        if (rs.next()) {
            MessageMQDTO message = new MessageMQDTO();
            message.setId(rs.getLong("ID"));
            message.setQueue(new QueueMQDTO());
            message.getQueue().setId(rs.getLong("QUEUE"));
            message.setMessage(rs.getString("MESSAGE"));
            message.setStatus(StatusMessageMQ.statusFromValue(rs.getInt("STATUS")));
            message.setDateIn(rs.getDate("DATE_IN"));
            message.setDateEx(rs.getDate("DATE_EX"));
            message.setCodEx(rs.getInt("COD_EX"));
            return message;
        }
        return null;
    };

    private static final RowMapper<MessageMQDTO> MAP_LIST_RESULT = (rs, index) -> {
        MessageMQDTO message = new MessageMQDTO();
        message.setId(rs.getLong("ID"));
        message.setQueue(new QueueMQDTO());
        message.getQueue().setId(rs.getLong("QUEUE"));
        message.setMessage(rs.getString("MESSAGE"));
        message.setStatus(StatusMessageMQ.statusFromValue(rs.getInt("STATUS")));
        message.setDateIn(rs.getDate("DATE_IN"));
        message.setDateEx(rs.getDate("DATE_EX"));
        message.setCodEx(rs.getInt("COD_EX"));
        return message;
    };

    // DEPENDECIES
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public MessageMQDTO getById(MessageMQDTO dto) throws DataAccessException {
        return jdbcTemplate.query(FIND_BY_ID, new Object[] { dto.getId() }, MAP_SINGLE_RESULT);
    }

    @Override
    public MessageMQDTO save(MessageMQDTO dto) throws DataAccessException {
        Long id = jdbcTemplate.queryForObject(SEQUENCE, Long.class);
        jdbcTemplate.update(INSERT, id, dto.getQueue().getId(), dto.getMessage(), dto.getStatus().value(), dto.getDateIn(), dto.getDateEx(),
                dto.getCodEx());
        dto.setId(id);
        return dto;
    }

    @Override
    public void update(MessageMQDTO dto) throws DataAccessException {
        jdbcTemplate.update(UPDATE, dto.getStatus().value(), dto.getStatusDetail(), dto.getId());
    }

    @Override
    public void delete(MessageMQDTO dto) throws DataAccessException {
        jdbcTemplate.update(DELETE, dto.getId());
    }

    @Override
    public List<MessageMQDTO> getAll() throws DataAccessException {
        return jdbcTemplate.query(FIND, MAP_LIST_RESULT);
    }

    @Override
    public List<MessageMQDTO> find(MessageMQDTO criteria) throws DataAccessException {
        if (criteria == null)
            criteria = new MessageMQDTO();

        StringBuilder sqlBuild = new StringBuilder(FIND);
        List<Object> values = new ArrayList<Object>();
        boolean firstCondition = true;
        if (criteria.getQueue() != null && criteria.getQueue().getId() != null) {
            sqlBuild.append(firstCondition ? SQLToken.WHERE : SQLToken.AND).append(" QUEUE = ? ");
            values.add(criteria.getQueue().getId());
            firstCondition = false;
        }
        if (criteria.getStatus() != null) {
            sqlBuild.append(firstCondition ? SQLToken.WHERE : SQLToken.AND).append(" STATUS = ? ");
            values.add(criteria.getStatus().value());
            firstCondition = false;
        }
        if (criteria.getDateEx() != null) {
            sqlBuild.append(firstCondition ? SQLToken.WHERE : SQLToken.AND).append(" (DATE_EX <= ? or DATE_EX is null )");
            values.add(criteria.getDateEx());
            firstCondition = false;
        }

        sqlBuild.append(SQLToken.ORDERBY).append("ID").append(SQLToken.ASC);

        return jdbcTemplate.query(sqlBuild.toString(), values.toArray(new Object[values.size()]), MAP_LIST_RESULT);
    }

}
