package es.gossan.mq.it.data.system;

import java.util.Collections;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.core.CachePool;
import es.gossan.mq.it.connector.TokenBeGossanConnector;
import es.gossan.mq.it.data.exception.DataErrorException;

@Service("gsParamService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class GSParamServiceImpl implements GSParamService {

    private static final int MAX_TIME_ALIVE = 1000 * 60 * 60 * 24;

    @Autowired
    private TokenBeGossanConnector tokenBeGossanService;

    @Autowired
    protected RestTemplate restTemplate;

    @Override
    public Optional<ParamGSDTO> find(FinalParamGSEnum param) throws DataErrorException {
        return find(param.getKey());
    }

    @Override
    public Optional<ParamGSDTO> find(String key) throws DataErrorException {

        ParamGSDTO cdto = (ParamGSDTO) CachePool.service.getResource(this.getClass().getName(), String.valueOf(key));
        if (cdto != null) {
            return Optional.of(cdto);
        }

        try {
            String urlRequest = new StringBuilder(tokenBeGossanService.urlContextService()).append(BEURI.SYSTEM.CONTROLLER_GSPARAM).append("/")
                    .append(key).toString();
            ResponseEntity<ParamGSDTO> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), ParamGSDTO.class);
            if (responseEntity.hasBody()) {
                CachePool.service.addResource(this.getClass().getName(), String.valueOf(responseEntity.getBody().getId()), responseEntity.getBody(),
                        MAX_TIME_ALIVE);
                return Optional.of(responseEntity.getBody());
            }
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
        return Optional.empty();
    }

    protected HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.AUTH, tokenBeGossanService.getToken());
        return headers;
    }

}
