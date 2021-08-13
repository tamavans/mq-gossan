package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.PaqueteServicioGolixPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("paqueteServicioGolixPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class PaqueteServicioGolixPRService extends AdapterBeGossanRestService<PaqueteServicioGolixPRDTO> {

    /**
     * 
     */
    private static final long serialVersionUID = -5109646720364412929L;

    public PaqueteServicioGolixPRService() {
        super(BEURI.PR.CONTROLLER_PR_PAQUETE_SERVICIO_GOLIX, PaqueteServicioGolixPRDTO.class, PaqueteServicioGolixPRDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

}
