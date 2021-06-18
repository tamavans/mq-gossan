package es.gossan.mq.it.thirdparties.ptv.movil.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioPtvMovilPRService;

@Component("serviciosContratablesPTV")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesPTVImpl implements ServiciosContratablesPTV {

    @Autowired
    private ServicioPtvMovilPRService servicioPtvMovilPRService;

    @Override
    public Map<Long, List<ServicioPTVMovilPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioPTVMovilPRDTO>> map = new HashMap<>();
        List<ServicioPTVMovilPRDTO> list = servicioPtvMovilPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioPTVMovilPRDTO servicioPTV : list) {
                if (!map.containsKey(servicioPTV.getCodServicio())) {
                    map.put(servicioPTV.getCodServicio(), new ArrayList<>());
                }

                map.get(servicioPTV.getCodServicio()).add(servicioPTV);
            }
        }
        return map;
    }
}
