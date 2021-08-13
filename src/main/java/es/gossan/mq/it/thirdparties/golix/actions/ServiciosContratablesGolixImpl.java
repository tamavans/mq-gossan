package es.gossan.mq.it.thirdparties.golix.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.PaqueteServicioGolixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.PaqueteServicioGolixPRService;

@Component("serviciosContratablesGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesGolixImpl implements ServiciosContratablesGolix {

    @Autowired
    private PaqueteServicioGolixPRService paqueteServicioGolixPRService;

    @Override
    public Map<Long, Map<Long, List<PaqueteServicioGolixPRDTO>>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, Map<Long, List<PaqueteServicioGolixPRDTO>>> map = new HashMap<>();
        List<PaqueteServicioGolixPRDTO> list = paqueteServicioGolixPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (PaqueteServicioGolixPRDTO paqueteServicioGolix : list) {
                if (!map.containsKey(paqueteServicioGolix.getPaquete().getId())) {
                    map.put(paqueteServicioGolix.getPaquete().getId(), new HashMap<>());
                }

                if (!map.get(paqueteServicioGolix.getPaquete().getId()).containsKey(paqueteServicioGolix.getServicio().getId())) {
                    map.get(paqueteServicioGolix.getPaquete().getId()).put(paqueteServicioGolix.getServicio().getId(), new ArrayList<>());
                }

                map.get(paqueteServicioGolix.getPaquete().getId()).get(paqueteServicioGolix.getServicio().getId()).add(paqueteServicioGolix);
            }
        }
        return map;
    }
}
