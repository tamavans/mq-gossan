package es.gossan.mq.it.thirdparties.finetwork.actions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioFinetworkPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioFinetworkPRService;

@Component("serviciosContratablesFinetwork")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesFinetworkImpl implements ServiciosContratablesFinetwork {

    @Autowired
    private ServicioFinetworkPRService servicioFinetworkPRService;

    @Override
    public Map<Long, ServicioFinetworkPRDTO> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, ServicioFinetworkPRDTO> map = new HashMap<>();
        List<ServicioFinetworkPRDTO> list = servicioFinetworkPRService.findAll();
        if (list != null && !list.isEmpty()) {
            for (ServicioFinetworkPRDTO servicioFinetwork : list) {
                map.put(servicioFinetwork.getCodServicio(), servicioFinetwork);
            }
        }
        return map;
    }
}
