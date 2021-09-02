package es.gossan.mq.it.thirdparties.golix.actions;

import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioGolixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesGolix {

    Map<Long, ServicioGolixPRDTO> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
