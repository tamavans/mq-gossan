package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioPTVFtthPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioPtvFtthPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioPtvFtthPRServiceImpl extends AdapterBeGossanRestService<ServicioPTVFtthPRDTO> implements ServicioPtvFtthPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -388911248983899298L;

    public ServicioPtvFtthPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_PTV_FTTH, ServicioPTVFtthPRDTO.class, ServicioPTVFtthPRDTO[].class);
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
