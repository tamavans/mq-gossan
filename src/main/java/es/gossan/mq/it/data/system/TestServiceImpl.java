package es.gossan.mq.it.data.system;

import java.util.Collections;

import javax.annotation.PostConstruct;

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

import es.gossan.common.dto.test.DataDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.connector.TokenBeGossanConnector;

@Service("testService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class TestServiceImpl implements TestService {

    @Autowired
    private TokenBeGossanConnector tokenBeGossanService;

    @Autowired
    protected RestTemplate restTemplate;

    private String urlService;

    @PostConstruct
    public void init() {
        urlService = new StringBuilder(tokenBeGossanService.urlContextService()).append(BEURI.SYSTEM.CONTROLLER_TEST).toString();
    }

    protected HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.AUTH, tokenBeGossanService.getToken());
        return headers;
    }

    public DataDTO dataPost(DataDTO data) {
        String urlRequest = new StringBuilder(urlService).append("/data").toString();
        ResponseEntity<DataDTO> responseEntity = restTemplate.postForEntity(urlRequest, new HttpEntity<DataDTO>(data, httpHeaders()), DataDTO.class);
        return responseEntity.getBody();
    }

    @Override
    public DataDTO dataGet() {
        String urlRequest = new StringBuilder(urlService).append("/data").toString();
        ResponseEntity<DataDTO> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                DataDTO.class);
        return responseEntity.getBody();
    }

}
