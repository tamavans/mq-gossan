package es.gossan.mq.core;

import java.io.Serializable;
import java.util.List;

import es.gossan.common.dto.core.BasicDTO;
import es.gossan.mq.core.exceptions.BusinessException;
import es.gossan.mq.core.exceptions.RuleBusinessException;

/**
 * 
 * @author jmsanchezmartagon
 * 
 * @param <E>
 * @param <DAO>
 */
public interface BasicService<E extends BasicDTO, DAO extends BaseMapperInterface<E>> extends Serializable {

    void init();

    E create(E entity) throws RuleBusinessException, BusinessException;

    void delete(E entity) throws RuleBusinessException, BusinessException;

    E modify(E entity) throws RuleBusinessException, BusinessException;

    E findById(E dto) throws RuleBusinessException, BusinessException;

    List<E> findAll() throws RuleBusinessException, BusinessException;

    List<E> find(E dto) throws RuleBusinessException, BusinessException;
}