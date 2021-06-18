package es.gossan.mq.core;

import java.util.List;

import org.springframework.dao.DataAccessException;

import es.gossan.common.dto.core.BasicDTO;

/**
 * 
 * @author jmsanchezmartagon
 * 
 * @param <E>
 *            objeto de dominio.
 */
public interface BaseMapperInterface<E extends BasicDTO> {

    /**
     * Obtiene el objeto de dominio con id indicado.
     * 
     * @param dto
     *            será oblitorio que informe el campo cod.
     * @return devuelve la entidad si existe, en otro caso null.
     */
    E getById(E dto) throws DataAccessException;

    /**
     * persiste un objeto de dominio.
     * 
     * @param dto
     *            objeto a persistir
     */
    E save(E dto) throws DataAccessException;

    /**
     * Actualiza un objeto de dominio.
     * 
     * @param dto
     * @return devuelve el objeto actualizado.
     * @throws GossanMapperException
     */
    void update(E dto) throws DataAccessException;

    /**
     * elimina el objeto de dominio por id.
     * 
     * @param dto
     *            obligatorio informar el id.
     * @return entidad.
     */
    void delete(E dto) throws DataAccessException;

    /**
     * Devuelve todos los elementos de domino.
     * 
     * @return listado de elementos.
     * @throws GossanMapperException
     */
    List<E> getAll() throws DataAccessException;

    /**
     * Devuelve todos los elementos de domino que cumplen con las condiciones del objeto criteria.
     * 
     * @param criteria
     * @return listado de elementos.
     * @throws GossanMapperException
     */
    List<E> find(E criteria) throws DataAccessException;

}
