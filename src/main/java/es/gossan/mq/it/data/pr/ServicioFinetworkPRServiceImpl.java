package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioFinetworkPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioFinetworkPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioFinetworkPRServiceImpl extends AdapterBeGossanRestService<ServicioFinetworkPRDTO> implements ServicioFinetworkPRService {

    /**
     * 
     */
    private static final long serialVersionUID = 1783557403140771775L;

    public ServicioFinetworkPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_FINETWORK, ServicioFinetworkPRDTO.class, ServicioFinetworkPRDTO[].class);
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
