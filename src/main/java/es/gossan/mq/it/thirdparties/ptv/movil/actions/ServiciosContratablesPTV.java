package es.gossan.mq.it.thirdparties.ptv.movil.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesPTV {

    Map<Long, List<ServicioPTVMovilPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
