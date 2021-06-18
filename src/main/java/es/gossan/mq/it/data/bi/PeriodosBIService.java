package es.gossan.mq.it.data.bi;

import es.gossan.common.dto.app.bi.facturacion.PeriodosBIDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface PeriodosBIService extends BeGossanBasicService<PeriodosBIDTO> {

    PeriodosBIDTO obtenerSiguientePeriodoAFacturarCliente(PeriodosBIDTO dto) throws DataRuleException, DataErrorException;

}
