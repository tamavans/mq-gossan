package es.gossan.mq.it.thirdparties.opencable.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioOpencablePRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesOpencable {

    Map<Long, List<ServicioOpencablePRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
