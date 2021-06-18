package es.gossan.mq.it.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import es.gossan.common.dto.core.BasicDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.core.CachePool;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.connector.TokenBeGossanConnector;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import lombok.Getter;

public abstract class AdapterBeGossanRestService<E extends BasicDTO> implements BeGossanBasicService<E> {

    /**
     * 
     */
    private static final long serialVersionUID = -4690412787219132608L;

    @Autowired
    private TokenBeGossanConnector tokenBeGossanService;

    @Autowired
    protected RestTemplate restTemplate;
    private Class<E> entityClass = null;
    private Class<E[]> listEntityClass = null;

    @Getter
    private String urlService;

    public AdapterBeGossanRestService(String servicePath, Class<E> entityClass, Class<E[]> listEntityClass) {
        this.urlService = servicePath;
        this.entityClass = entityClass;
        this.listEntityClass = listEntityClass;
    }

    public boolean isCacheEnabled() {
        return false;
    }

    public long maxTimeAlive() {
        return 0l;
    }

    @PostConstruct
    public void init() {
        urlService = new StringBuilder(tokenBeGossanService.urlContextService()).append(urlService).toString();
    }

    protected HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.AUTH, tokenBeGossanService.getToken());
        return headers;
    }

    @Override
    public E create(E entity) throws DataRuleException, DataErrorException {

        try {
            String urlRequest = new StringBuilder(urlService).append("/").toString();
            ResponseEntity<E> response = restTemplate.postForEntity(urlRequest, new HttpEntity<E>(entity, httpHeaders()), entityClass);
            return response.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void delete(E entity) throws DataRuleException, DataErrorException {

        try {
            String urlRequest = new StringBuilder(urlService).append("/").append(entity.getId()).toString();
            restTemplate.exchange(urlRequest, //
                    HttpMethod.DELETE, //
                    new HttpEntity<Object>(httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public E modify(E entity) throws DataRuleException, DataErrorException {
        String urlRequest = new StringBuilder(urlService).append("/").toString();

        try {
            ResponseEntity<E> response = restTemplate.exchange(urlRequest, HttpMethod.PUT, new HttpEntity<E>(entity, httpHeaders()), entityClass);
            return response.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public E findById(E dto) throws DataRuleException, DataErrorException {
        if (isCacheEnabled()) {
            @SuppressWarnings("unchecked")
            E cdto = (E) CachePool.service.getResource(this.getClass().getName(), String.valueOf(dto.getId()));
            if (cdto != null) {
                return cdto;
            }
        }

        try {
            String urlRequest = new StringBuilder(urlService).append("/").append(dto.getId()).toString();
            ResponseEntity<E> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), entityClass);
            if (responseEntity.getBody() != null && isCacheEnabled()) {
                CachePool.service.addResource(this.getClass().getName(), String.valueOf(responseEntity.getBody().getId()), responseEntity.getBody(),
                        maxTimeAlive());
            }
            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }

    }

    @Override
    public List<E> findAll() throws DataRuleException, DataErrorException {
        if (isCacheEnabled()) {
            @SuppressWarnings("unchecked")
            List<E> cdto = (List<E>) CachePool.service.getResource(this.getClass().getName(), "ALL");
            if (cdto != null) {
                return cdto;
            }
        }

        try {
            List<E> list = null;
            String urlRequest = new StringBuilder(urlService).append("/").toString();
            ResponseEntity<E[]> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), listEntityClass);
            if (responseEntity.getBody() != null) {
                list = toList(responseEntity.getBody());
                if (isCacheEnabled()) {
                    CachePool.service.addResource(this.getClass().getName(), "ALL", list, maxTimeAlive());
                }
            }
            return list;
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<E> find(E dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(urlService).append("/").append("search").toString();
            ResponseEntity<E[]> responseEntity = restTemplate.postForEntity(urlRequest, new HttpEntity<E>(dto, httpHeaders()), listEntityClass);
            if (responseEntity.getBody() != null) {

                return toList(responseEntity.getBody());
            }
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
        }
        return null;
    }

    private List<E> toList(E[] elements) {
        List<E> list = new ArrayList<E>(elements.length + 10);
        for (E item : elements) {
            list.add(item);
        }
        return list;
    }

}
