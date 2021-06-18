package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("gestionDocumentalCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class GestionDocumentalCCServiceImpl extends AdapterBeGossanRestService<GestionDocumentalCCDTO> implements GestionDocumentalCCService {

    /**
     * 
     */
    private static final long serialVersionUID = 7538664085621091835L;

    public GestionDocumentalCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_GESTIONDOCUMENTAL, GestionDocumentalCCDTO.class, GestionDocumentalCCDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

    @Override
    public long maxTimeAlive() {
        return 1000 * 60 * 10; // 10 minutos
    }

    @Override
    public StreamDTO file(GestionDocumentalCCDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/file/").append(dto.getId()).toString();
            ResponseEntity<StreamDTO> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), StreamDTO.class);
            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

}
