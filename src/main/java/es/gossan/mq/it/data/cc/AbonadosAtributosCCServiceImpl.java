package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("abonadosAtributosCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AbonadosAtributosCCServiceImpl extends AdapterBeGossanRestService<AbonadoAtributoCCDTO> implements AbonadosAtributosCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -3122338227842766352L;

    public AbonadosAtributosCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_ABONADOATRIBUTO, AbonadoAtributoCCDTO.class, AbonadoAtributoCCDTO[].class);
    }

    public AbonadoAtributoCCDTO persistir(AbonadoAtributoCCDTO entity) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/persistir").toString();
            ResponseEntity<AbonadoAtributoCCDTO> response = restTemplate.postForEntity(urlRequest,
                    new HttpEntity<AbonadoAtributoCCDTO>(entity, httpHeaders()), AbonadoAtributoCCDTO.class);
            return response.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public void delete(AbonadoAtributoCCDTO entity) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/").append(entity.getAbonado().getId()).append("/")
                    .append(entity.getAtributo().getId()).toString();
            restTemplate.exchange(urlRequest, //
                    HttpMethod.DELETE, //
                    new HttpEntity<Object>(httpHeaders()), Void.class);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

}
