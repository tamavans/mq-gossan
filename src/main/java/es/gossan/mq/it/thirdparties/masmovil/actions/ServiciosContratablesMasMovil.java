package es.gossan.mq.it.thirdparties.masmovil.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesMasMovil {

    Map<Long, List<ServicioMasMovilPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
