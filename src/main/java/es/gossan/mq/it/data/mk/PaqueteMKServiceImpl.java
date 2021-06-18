package es.gossan.mq.it.data.mk;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("paquetesMKService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class PaqueteMKServiceImpl extends AdapterBeGossanRestService<PaquetesMKDTO> implements PaqueteMKService {

    /**
     * 
     */
    private static final long serialVersionUID = -3768015057396486836L;

    public PaqueteMKServiceImpl() {
        super(BEURI.MK.CONTROLLER_MK_PAQUETES, PaquetesMKDTO.class, PaquetesMKDTO[].class);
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
