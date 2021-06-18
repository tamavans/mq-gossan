package es.gossan.mq.it.data.cc;

import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface ClienteAtributoCCService extends BeGossanBasicService<ClienteAtributoCCDTO> {

    ClienteAtributoCCDTO persistir(ClienteAtributoCCDTO entity) throws DataRuleException, DataErrorException;
}
