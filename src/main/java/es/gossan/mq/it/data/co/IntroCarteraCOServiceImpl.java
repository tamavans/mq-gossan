package es.gossan.mq.it.data.co;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.co.cobros.IntroCarteraCODTO;
import es.gossan.common.dto.app.sp.incidencias.IncidenciasSPDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("introCarteraCOService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class IntroCarteraCOServiceImpl extends AdapterBeGossanRestService<IntroCarteraCODTO> implements IntroCarteraCOService {

    /**
     * 
     */
    private static final long serialVersionUID = -6305002664166168023L;

    public IntroCarteraCOServiceImpl() {
        super(BEURI.CO.CONTROLLER_CO_INTROCARTERA, IntroCarteraCODTO.class, IntroCarteraCODTO[].class);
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
    public List<Double> obtenerImporteIncidencia(IncidenciasSPDTO dto) throws DataErrorException, DataRuleException {
        try {
            List<Double> list = null;

            String urlRequest = new StringBuilder(getUrlService()).append("/obtenerImporteIncidencia/").append(dto.getId()).toString();
            ResponseEntity<Double[]> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), Double[].class);

            if (responseEntity.getBody() != null) {
                list = Arrays.asList(responseEntity.getBody());
            }
            return list;
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }
}
