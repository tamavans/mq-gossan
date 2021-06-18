package es.gossan.mq.it.data.co;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.co.cobros.CarteraCODTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface CarteraCOService extends BeGossanBasicService<CarteraCODTO> {

    Double deudaTotalCliente(ClienteCCDTO dto) throws DataErrorException, DataRuleException;

    Double obtenerImporteClienteCartera(ClienteCCDTO dto) throws DataErrorException, DataRuleException;

}
