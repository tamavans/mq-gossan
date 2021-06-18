package es.gossan.mq.it.data.co;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.core.exceptions.RuleIOException;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

@Service("carteraCOService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class CarteraCOServiceImpl extends AdapterBeGossanRestService<CarteraCODTO> implements CarteraCOService {

    /**
     * 
     */
    private static final long serialVersionUID = 1568542782991220168L;

    public CarteraCOServiceImpl() {
        super(BEURI.CO.CONTROLLER_CO_CARTERA, CarteraCODTO.class, CarteraCODTO[].class);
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
    public Double deudaTotalCliente(ClienteCCDTO dto) throws DataErrorException, DataRuleException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/deudaTotalCliente/").append(dto.getId()).toString();
            ResponseEntity<Double> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), Double.class);

            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }

    @Override
    public Double obtenerImporteClienteCartera(ClienteCCDTO dto) throws DataErrorException, DataRuleException {
        try {
            String urlRequest = new StringBuilder(getUrlService()).append("/obtenerImporteClienteCartera/").append(dto.getId()).toString();
            ResponseEntity<Double> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(httpHeaders()), Double.class);

            return responseEntity.getBody();
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuleIOException)
                throw new DataRuleException(ex.getMessage());
            throw new DataErrorException(ex);
        }
    }
}
