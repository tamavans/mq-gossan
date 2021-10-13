package es.gossan.mq.it.data.mk;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.mk.comercial.ServiciosMKDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("serviciosMKService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosMKServiceImpl extends AdapterBeGossanRestService<ServiciosMKDTO> implements ServiciosMKService {

    /**
     * 
     */
    private static final long serialVersionUID = 1478861949395740714L;

    public ServiciosMKServiceImpl() {
        super(BEURI.MK.CONTROLLER_MK_SERVICIOS, ServiciosMKDTO.class, ServiciosMKDTO[].class);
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
