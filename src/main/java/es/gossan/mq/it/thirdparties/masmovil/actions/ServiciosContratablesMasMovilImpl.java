package es.gossan.mq.it.thirdparties.masmovil.actions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioMasmovilPRService;

@Component("serviciosContratablesMasMovil")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesMasMovilImpl implements ServiciosContratablesMasMovil {

    @Autowired
    private ServicioMasmovilPRService servicioMasMovilPRService;

    @Override
    public Map<Long, List<ServicioMasMovilPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, List<ServicioMasMovilPRDTO>> map = new HashMap<>();
        List<ServicioMasMovilPRDTO> list = servicioMasMovilPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioMasMovilPRDTO servicioMasMovil : list) {
                if (!map.containsKey(servicioMasMovil.getCodServicio())) {
                    map.put(servicioMasMovil.getCodServicio(), new ArrayList<ServicioMasMovilPRDTO>());
                }
                map.get(servicioMasMovil.getCodServicio()).add(servicioMasMovil);
            }
        }
        return map;
    }
}
