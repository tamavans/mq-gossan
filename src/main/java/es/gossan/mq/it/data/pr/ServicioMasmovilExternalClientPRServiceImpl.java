package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioMasmovilExternalClientPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioMasmovilExternalClientPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioMasmovilExternalClientPRServiceImpl extends AdapterBeGossanRestService<ServicioMasmovilExternalClientPRDTO>
        implements ServicioMasmovilExternalClientPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -6304496148923797363L;

    public ServicioMasmovilExternalClientPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_MASMOVIL_EXTERNAL_CLIENT, ServicioMasmovilExternalClientPRDTO.class,
                ServicioMasmovilExternalClientPRDTO[].class);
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
