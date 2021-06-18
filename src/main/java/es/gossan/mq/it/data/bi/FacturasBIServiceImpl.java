package es.gossan.mq.it.data.bi;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("facturasBIService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class FacturasBIServiceImpl extends AdapterBeGossanRestService<FacturaBIDTO> implements FacturasBIService {

    /**
     * 
     */
    private static final long serialVersionUID = 4315277424468408378L;

    public FacturasBIServiceImpl() {
        super(BEURI.BI.CONTROLLER_BI_FACTURA, FacturaBIDTO.class, FacturaBIDTO[].class);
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
    public FacturaBIDTO findHeader(FacturaBIDTO dto) throws DataRuleException, DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/findHeader/").append(dto.getId()).toString();
            ResponseEntity<FacturaBIDTO> responseEntity = restTemplate.exchange(urlRequest, HttpMethod.GET, new HttpEntity<Object>(httpHeaders()),
                    FacturaBIDTO.class);
            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }

    }
}
