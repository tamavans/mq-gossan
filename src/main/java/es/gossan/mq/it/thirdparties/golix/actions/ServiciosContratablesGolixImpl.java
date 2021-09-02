package es.gossan.mq.it.thirdparties.golix.actions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.pr.ServicioGolixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioGolixPRService;

@Component("serviciosContratablesGolix")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
class ServiciosContratablesGolixImpl implements ServiciosContratablesGolix {

    @Autowired
    private ServicioGolixPRService servicioGolixPRService;

    @Override
    public Map<Long, ServicioGolixPRDTO> serviciosDisponibles() throws DataRuleException, DataErrorException {
        Map<Long, ServicioGolixPRDTO> map = new HashMap<>();
        List<ServicioGolixPRDTO> listServicioGolix = servicioGolixPRService.findAll();
        if (listServicioGolix != null && !listServicioGolix.isEmpty()) {
            for (ServicioGolixPRDTO servicioGolixLoop : listServicioGolix) {
                map.put(servicioGolixLoop.getServicio().getId(), servicioGolixLoop);
            }
        }
        return map;
    }
}
