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
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("abonadoServicioCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AbonadoServicioCCServiceImpl extends AdapterBeGossanRestService<AbonadoServicioCCDTO> implements AbonadoServicioCCService {

    /**
     * 
     */
    private static final long serialVersionUID = 2219386139004084968L;

    public AbonadoServicioCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_ABONADOSERVICIO, AbonadoServicioCCDTO.class, AbonadoServicioCCDTO[].class);
    }

    @Override
    public List<AbonadoServicioCCDTO> todos(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {
        try {
            List<AbonadoServicioCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/todos/").append(abonado.getId()).toString();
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
}
