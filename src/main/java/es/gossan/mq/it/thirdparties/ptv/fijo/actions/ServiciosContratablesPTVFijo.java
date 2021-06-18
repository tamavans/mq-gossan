package es.gossan.mq.it.thirdparties.ptv.fijo.actions;

import java.util.List;
import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioPTVFijoPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesPTVFijo {

    Map<Long, List<ServicioPTVFijoPRDTO>> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
