package es.gossan.mq.it.data.cc;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.abonados.AbonadoArticuloCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("abonadoArticuloCCService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class AbonadoArticuloCCServiceImpl extends AdapterBeGossanRestService<AbonadoArticuloCCDTO> implements AbonadoArticuloCCService {

    /**
     * 
     */
    private static final long serialVersionUID = -6596651026628106233L;

    public AbonadoArticuloCCServiceImpl() {
        super(BEURI.CC.CONTROLLER_CC_ABONADOARTICULO, AbonadoArticuloCCDTO.class, AbonadoArticuloCCDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

    @Override
    public List<AbonadoArticuloCCDTO> obtenerArticulosInstalados(AbonadoArticuloCCDTO dto) throws DataRuleException, DataErrorException {

        try {
            List<AbonadoArticuloCCDTO> list = null;
            String urlRequest = new StringBuilder(super.getUrlService()).append("/obtenerArticulosInstalados").toString();
            ResponseEntity<AbonadoArticuloCCDTO[]> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.POST,
                    new HttpEntity<AbonadoArticuloCCDTO>(dto, httpHeaders()), AbonadoArticuloCCDTO[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;

        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }
}
