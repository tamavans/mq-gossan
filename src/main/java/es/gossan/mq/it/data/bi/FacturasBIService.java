package es.gossan.mq.it.data.bi;

import es.gossan.common.dto.app.bi.facturacion.FacturaBIDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface FacturasBIService extends BeGossanBasicService<FacturaBIDTO> {

    FacturaBIDTO findHeader(FacturaBIDTO dto) throws DataRuleException, DataErrorException;

}
