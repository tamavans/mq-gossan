package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioGolixPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioGolixPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioGolixPRServiceImpl extends AdapterBeGossanRestService<ServicioGolixPRDTO> implements ServicioGolixPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -5109646720364412929L;

    public ServicioGolixPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_GOLIX, ServicioGolixPRDTO.class, ServicioGolixPRDTO[].class);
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
