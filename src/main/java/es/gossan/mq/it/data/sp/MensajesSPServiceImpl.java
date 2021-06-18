package es.gossan.mq.it.data.sp;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.sp.incidencias.MensajesSPDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("mensajesSPService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class MensajesSPServiceImpl extends AdapterBeGossanRestService<MensajesSPDTO> implements MensajesSPService {

    /**
     * 
     */
    private static final long serialVersionUID = -7331933602722266871L;

    public MensajesSPServiceImpl() {
        super(BEURI.SP.CONTROLLER_SP_MENSAJES, MensajesSPDTO.class, MensajesSPDTO[].class);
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
