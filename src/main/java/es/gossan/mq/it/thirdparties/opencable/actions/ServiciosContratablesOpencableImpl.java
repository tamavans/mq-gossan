package es.gossan.mq.it.thirdparties.opencable.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioOpencablePRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioOpencablePRService;

@Component("serviciosContratablesOpencable")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesOpencableImpl implements ServiciosContratablesOpencable {

    @Autowired
    private ServicioOpencablePRService servicioOpencablePRService;

    @Override
    public Map<Long, List<ServicioOpencablePRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioOpencablePRDTO>> map = new HashMap<>();
        List<ServicioOpencablePRDTO> list = servicioOpencablePRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioOpencablePRDTO servicioOpencable : list) {
                if (!map.containsKey(servicioOpencable.getCodServicio())) {
                    map.put(servicioOpencable.getCodServicio(), new ArrayList<>());
                }
                map.get(servicioOpencable.getCodServicio()).add(servicioOpencable);
            }
        }
        return map;
    }
}
