package es.gossan.mq.it.thirdparties.ptv.fijo.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioPTVFijoPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioPtvFijoPRService;

@Component("serviciosContratablesPTVFijo")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesPTVFijoImpl implements ServiciosContratablesPTVFijo {

    @Autowired
    private ServicioPtvFijoPRService servicioPtvFijoPRService;

    @Override
    public Map<Long, List<ServicioPTVFijoPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioPTVFijoPRDTO>> map = new HashMap<>();
        List<ServicioPTVFijoPRDTO> list = servicioPtvFijoPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioPTVFijoPRDTO servicioPTV : list) {
                if (!map.containsKey(servicioPTV.getCodServicio())) {
                    map.put(servicioPTV.getCodServicio(), new ArrayList<>());
                }

                map.get(servicioPTV.getCodServicio()).add(servicioPTV);
            }
        }
        return map;
    }
}
