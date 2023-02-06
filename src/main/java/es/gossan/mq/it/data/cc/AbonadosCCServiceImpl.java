package es.gossan.mq.it.data.cc;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.CachePool;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("abonadosCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AbonadosCCServiceImpl extends AdapterBeGossanRestService<AbonadosCCDTO> implements AbonadosCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -3768015057396486836L;

    public AbonadosCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_ABONADO, AbonadosCCDTO.class, AbonadosCCDTO[].class);
    }

    @Override
    public AbonadosCCDTO getMinimalById(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        String cacheToken = "Min%d";

        if (isCacheEnabled()) {
            AbonadosCCDTO cdto = (AbonadosCCDTO) CachePool.service.getResource(this.getClass().getName(), String.format(cacheToken, dto.getId()));
            if (cdto != null) {
                return cdto;
            }
        }

        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/getMinimalById/").append(dto.getId()).toString();
            ResponseEntity<AbonadosCCDTO> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    AbonadosCCDTO.class);
            if (responseEntity.getBody() != null) {
                CachePool.service.addResource(this.getClass().getName(), String.format(cacheToken, responseEntity.getBody().getId()),
                        responseEntity.getBody(), maxTimeAlive());
            }
            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }

    }

    @Override
    public List<AbonadosCCDTO> getMinimalByFather(Long fatherId) throws DataRuleException, DataErrorException {

        try {
            List<AbonadosCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/minimalByFather/").append(fatherId).toString();
            ResponseEntity<AbonadosCCDTO[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    AbonadosCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<AbonadoServicioCCDTO> serviciosVigentesObligatoriosYOpcionales(AbonadosCCDTO dto) throws DataErrorException {
        try {
            List<AbonadoServicioCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/servicios/vigentes/").append(dto.getId()).toString();
            ResponseEntity<AbonadoServicioCCDTO[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET,
                    new HttpEntity<Object>(httpHeaders()), AbonadoServicioCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<Long> obtenerTodoServiciosOpcionales(AbonadosCCDTO dto) throws DataErrorException {
        try {
            List<Long> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/obtenerTodoServiciosOpcionales/").append(dto.getId()).toString();
            ResponseEntity<Long[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    Long[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public AbonadosCCDTO findById(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        if (dto.getCodSec() == null) {
            return super.findById(dto);
        } else {
            try {
                String urlRequest = new StringBuilder(super.getUrlService()).append("/").append(dto.getId()).append("/").append(dto.getCodSec())
                        .toString();
                ResponseEntity<AbonadosCCDTO> responseEntity = restTemplate.exchange(urlRequest, //
                        HttpMethod.GET, //
                        new HttpEntity<Object>(httpHeaders()), AbonadosCCDTO.class);

                return responseEntity.getBody();
            } catch (Exception ex) {
                if (ex.getCause() instanceof RuleIOException)
                    throw new DataRuleException(ex.getMessage());
                throw new DataErrorException(ex);
            }
        }
    }

    @Override
    public List<AbonadosCCDTO> findBasic(AbonadosCCDTO criteria) throws DataRuleException, DataErrorException {

        try {
            List<AbonadosCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/find-basic").toString();

            ResponseEntity<AbonadosCCDTO[]> responseEntity = restTemplate.postForEntity(urlRequest,
                    new HttpEntity<AbonadosCCDTO>(criteria, httpHeaders()), AbonadosCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public AbonadosCCDTO modify(AbonadosCCDTO entity) throws DataRuleException, DataErrorException {
        if (entity.getPropagateMQ() == null)
            entity.setPropagateMQ(Boolean.FALSE);
        return super.modify(entity);
    }

    @Override
    public AbonadosCCDTO findByIdWithDependencies(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/").append(dto.getId()).append("/with-dependencies").toString();
            ResponseEntity<AbonadosCCDTO> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), AbonadosCCDTO.class);

            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<AbonadosCCDTO> getChilds(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {

        try {
            List<AbonadosCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/getChilds/").append(dto.getId()).toString();
            ResponseEntity<AbonadosCCDTO[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    AbonadosCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public List<AbonadosCCDTO> obtenerHistoricoAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {

        try {
            List<AbonadosCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/obtenerHistoricoAbonado/").append(dto.getId()).toString();
            ResponseEntity<AbonadosCCDTO[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    AbonadosCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void bajaAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/bajaAbonado").toString();

            restTemplate.postForEntity(urlRequest, new HttpEntity<AbonadosCCDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void anularBajaAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/anularBajaAbonado").toString();

            restTemplate.postForEntity(urlRequest, new HttpEntity<AbonadosCCDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void rehabilitarAbonado(AbonadosCCDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/rehabilitarAbonado").toString();

            restTemplate.postForEntity(urlRequest, new HttpEntity<AbonadosCCDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }
}
