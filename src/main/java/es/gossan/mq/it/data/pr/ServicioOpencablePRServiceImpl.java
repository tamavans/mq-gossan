package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioOpencablePRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioOpencablePRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioOpencablePRServiceImpl extends AdapterBeGossanRestService<ServicioOpencablePRDTO> implements ServicioOpencablePRService {

    /**
     * 
     */
    private static final long serialVersionUID = -6323971747694561286L;

    public ServicioOpencablePRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_OPENCABLE, ServicioOpencablePRDTO.class, ServicioOpencablePRDTO[].class);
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
