package es.gossan.mq.it.thirdparties.golix.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.PaqueteServicioGolixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesGolix {

    Map<Long, Map<Long, List<PaqueteServicioGolixPRDTO>>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
