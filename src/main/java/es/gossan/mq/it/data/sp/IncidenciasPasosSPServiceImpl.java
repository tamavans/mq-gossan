package es.gossan.mq.it.data.sp;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.sp.incidencias.IncidenciasPasosSPDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;
import es.gossan.mq.it.data.exception.DataErrorException;

@Service("incidenciasPasosSPService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class IncidenciasPasosSPServiceImpl extends AdapterBeGossanRestService<IncidenciasPasosSPDTO> implements IncidenciasPasosSPService {

    /**
     * 
     */
    private static final long serialVersionUID = -863270450077259534L;

    public IncidenciasPasosSPServiceImpl() {
        super(BEURI.SP.CONTROLLER_SP_INCIDENCIASPASOS, IncidenciasPasosSPDTO.class, IncidenciasPasosSPDTO[].class);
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
    public void anvanzarIncidenciaTrabajo(IncidenciasPasosSPDTO dto) throws DataErrorException {
        try {
            String urlRequest = new StringBuilder(super.getUrlService()).append("/anvanzarIncidenciaTrabajo").toString();

            restTemplate.exchange(urlRequest, HttpMethod.POST, new HttpEntity<IncidenciasPasosSPDTO>(dto, httpHeaders()), Void.class);
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }
}
