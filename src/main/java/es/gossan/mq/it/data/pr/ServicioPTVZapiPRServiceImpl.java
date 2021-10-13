package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.ServicioPTVZapiPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("servicioPTVZapiPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ServicioPTVZapiPRServiceImpl extends AdapterBeGossanRestService<ServicioPTVZapiPRDTO> implements ServicioPTVZapiPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -9033303563840860890L;

    public ServicioPTVZapiPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_SERVICIO_PTV_ZAPI, ServicioPTVZapiPRDTO.class, ServicioPTVZapiPRDTO[].class);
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
