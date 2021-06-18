package es.gossan.mq.it.data.cc;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("direccionGEService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class DireccionGEServiceImpl extends AdapterBeGossanRestService<DireccionCCDTO> implements DireccionGEService {

    /**
     * 
     */
    private static final long serialVersionUID = -2918354416179899482L;

    public DireccionGEServiceImpl() {
        super(BEURI.GE.CONTROLLER_GE_DIRECCION, DireccionCCDTO.class, DireccionCCDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

    @Override
    public long maxTimeAlive() {
        return 1000 * 60 * 10; // 10 minutos
    }
}
