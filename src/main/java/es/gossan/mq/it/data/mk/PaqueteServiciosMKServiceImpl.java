package es.gossan.mq.it.data.mk;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.mk.comercial.PaqueteServicioMKDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("paqueteServiciosMKService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class PaqueteServiciosMKServiceImpl extends AdapterBeGossanRestService<PaqueteServicioMKDTO> implements PaqueteServiciosMKService {

    /**
     * 
     */
    private static final long serialVersionUID = -3768015057396486836L;

    public PaqueteServiciosMKServiceImpl() {
        super(BEURI.MK.CONTROLLER_MK_PAQUETESERVICIO, PaqueteServicioMKDTO.class, PaqueteServicioMKDTO[].class);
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
