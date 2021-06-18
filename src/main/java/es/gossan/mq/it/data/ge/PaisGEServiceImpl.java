package es.gossan.mq.it.data.ge;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("paisGEService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class PaisGEServiceImpl extends AdapterBeGossanRestService<PaisGEDTO> implements PaisGEService {

    /**
     * 
     */
    private static final long serialVersionUID = -3768015057396486836L;

    public PaisGEServiceImpl() {
        super(BEURI.GE.CONTROLLER_GE_PAIS, PaisGEDTO.class, PaisGEDTO[].class);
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
