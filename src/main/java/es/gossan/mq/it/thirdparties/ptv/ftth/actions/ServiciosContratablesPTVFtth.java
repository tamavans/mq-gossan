package es.gossan.mq.it.thirdparties.ptv.ftth.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioPTVFtthPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesPTVFtth {

    Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
