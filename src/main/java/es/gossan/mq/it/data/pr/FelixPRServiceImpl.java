package es.gossan.mq.it.data.pr;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;

import es.gossan.common.dto.app.pr.FelixPRDTO;
import es.gossan.common.utils.BEURI;
import es.gossan.mq.it.data.AdapterBeGossanRestService;

@Service("felixPRService")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class FelixPRServiceImpl extends AdapterBeGossanRestService<FelixPRDTO> implements FelixPRService {

    /**
     * 
     */
    private static final long serialVersionUID = -8860751761337937901L;

    public FelixPRServiceImpl() {
        super(BEURI.PR.CONTROLLER_PR_FELIX, FelixPRDTO.class, FelixPRDTO[].class);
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
