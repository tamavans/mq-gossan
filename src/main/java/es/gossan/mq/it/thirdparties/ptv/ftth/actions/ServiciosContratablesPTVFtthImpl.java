package es.gossan.mq.it.thirdparties.ptv.ftth.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioPTVFtthPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioPtvFtthPRService;

@Component("serviciosContratablesPTVFtth")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesPTVFtthImpl implements ServiciosContratablesPTVFtth {

    @Autowired
    private ServicioPtvFtthPRService servicioPtvFtthPRService;

    @Override
    public Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioPTVFtthPRDTO>> map = new HashMap<>();
        List<ServicioPTVFtthPRDTO> list = servicioPtvFtthPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioPTVFtthPRDTO servicioPTV : list) {
                if (!map.containsKey(servicioPTV.getCodServicio())) {
                    map.put(servicioPTV.getCodServicio(), new ArrayList<>());
                }

                map.get(servicioPTV.getCodServicio()).add(servicioPTV);
            }
        }
        return map;
    }
}
