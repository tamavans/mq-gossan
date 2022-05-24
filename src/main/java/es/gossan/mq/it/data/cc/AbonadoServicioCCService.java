package es.gossan.mq.it.data.cc;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface AbonadoServicioCCService extends BeGossanBasicService<AbonadoServicioCCDTO> {
    public List<AbonadoServicioCCDTO> todos(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException;
}
