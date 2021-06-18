package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("clienteAtributosCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ClienteAtributoCCServiceImpl extends AdapterBeGossanRestService<ClienteAtributoCCDTO> implements ClienteAtributoCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -3122338227842766352L;

    public ClienteAtributoCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_CLIENTEATRIBUTO, ClienteAtributoCCDTO.class, ClienteAtributoCCDTO[].class);
    }

    public ClienteAtributoCCDTO persistir(ClienteAtributoCCDTO entity) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/persistir").toString();
            ResponseEntity<ClienteAtributoCCDTO> response = restTemplate.postForEntity(urlRequest,
                    new HttpEntity<ClienteAtributoCCDTO>(entity, httpHeaders()), ClienteAtributoCCDTO.class);
            return response.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

}
