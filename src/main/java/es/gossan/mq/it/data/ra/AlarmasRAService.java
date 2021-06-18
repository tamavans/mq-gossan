package es.gossan.mq.it.data.ra;

import es.gossan.common.dto.app.ra.alarmas.AlarmasRADTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface AlarmasRAService extends BeGossanBasicService<AlarmasRADTO> {

    void updateProcesoEnvioAlarmaCliente(AlarmasRADTO dto) throws DataErrorException, DataRuleException;

}
