package es.gossan.mq.it.thirdparties.finetwork.actions;

import java.util.Map;

import es.gossan.common.dto.app.pr.ServicioFinetworkPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ServiciosContratablesFinetwork {

    Map<Long, ServicioFinetworkPRDTO> serviciosDisponibles() throws DataRuleException, DataErrorException;
}
