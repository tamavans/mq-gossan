package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioMasMovilPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioMasmovilPRService extends AdapterBeGossanRestService<ServicioMasMovilPRDTO> {

    /**
     * 
     */
    private static final long serialVersionUID = 5664835918002800419L;

    public ServicioMasmovilPRService() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_MASMOVIL, ServicioMasMovilPRDTO.class, ServicioMasMovilPRDTO[].class);
    }

    @Override
    public boolean isCacheEnabled() {
        return true;
    }

}
