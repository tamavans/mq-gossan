package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioPtvMovilPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioPtvMovilPRServiceImpl extends AdapterBeGossanRestService<ServicioPTVMovilPRDTO> implements ServicioPtvMovilPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -6818806748258245643L;

    public ServicioPtvMovilPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_PTV_MOVIL, ServicioPTVMovilPRDTO.class, ServicioPTVMovilPRDTO[].class);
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
