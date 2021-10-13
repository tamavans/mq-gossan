package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioPTVFijoPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioPtvFijoPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioPtvFijoPRServiceImpl extends AdapterBeGossanRestService<ServicioPTVFijoPRDTO> implements ServicioPtvFijoPRService {

    /**
     * 
     */
    private static final long serialVersionUID = 6985398696413044921L;

    public ServicioPtvFijoPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_PTV_FIJO, ServicioPTVFijoPRDTO.class, ServicioPTVFijoPRDTO[].class);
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
