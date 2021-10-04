package es.gossan.mq.it.comunication;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.it.connector.TokenBeGossanConnector;
import es.gossan.mq.it.data.exception.DataErrorException;

@Service("mailService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class MailServiceImpl implements MailService {

    @Autowired
    private TokenBeGossanConnector tokenBeGossanService;

    @Autowired
    protected RestTemplate restTemplate;

    @Override
    public void send(MailDTO dto) throws DataErrorException {
        try {
            String urlRequest = new StringBuilder(tokenBeGossanService.urlContextService()).append(BEURI.SYSTEM.CONTROLLER_MAIL).append("/enviar")
                    .toString();
            restTemplate.postForEntity(urlRequest, new HttpEntity<MailDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void send(MailDTO dto, ClienteCCDTO cliente) throws DataErrorException {
        try {
            String urlRequest = new StringBuilder(tokenBeGossanService.urlContextService()).append(BEURI.SYSTEM.CONTROLLER_MAIL).append("/enviar/")
                    .append(cliente.getId()).toString();
            restTemplate.postForEntity(urlRequest, new HttpEntity<MailDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    protected HttpHeaders httpHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.AUTH, tokenBeGossanService.getToken());
        return headers;
    }

}