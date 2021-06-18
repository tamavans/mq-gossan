package es.gossan.mq.it.data.cc;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface AbonadosAtributosCCService extends BeGossanBasicService<AbonadoAtributoCCDTO> {

    AbonadoAtributoCCDTO persistir(AbonadoAtributoCCDTO entity) throws DataRuleException, DataErrorException;

}
