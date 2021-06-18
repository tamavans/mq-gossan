package es.gossan.mq.it.data;

import java.io.Serializable;
import java.util.List;

import es.gossan.common.dto.core.BasicDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

/**
 * 
 * @author jmsanchezmartagon
 * 
 * @param <E>
 * @param <DAO>
 */
public interface BeGossanBasicService<E extends BasicDTO> extends Serializable {

    void init();

    E create(E entity) throws DataRuleException, DataErrorException;

    void delete(E entity) throws DataRuleException, DataErrorException;

    E modify(E entity) throws DataRuleException, DataErrorException;

    E findById(E dto) throws DataRuleException, DataErrorException;

    List<E> findAll() throws DataRuleException, DataErrorException;

    List<E> find(E dto) throws DataRuleException, DataErrorException;
}