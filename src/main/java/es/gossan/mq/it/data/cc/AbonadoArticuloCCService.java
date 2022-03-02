package es.gossan.mq.it.data.cc;

import java.util.List;

import es.gossan.common.dto.app.cc.abonados.AbonadoArticuloCCDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface AbonadoArticuloCCService extends BeGossanBasicService<AbonadoArticuloCCDTO> {

    List<AbonadoArticuloCCDTO> obtenerArticulosInstalados(AbonadoArticuloCCDTO dto) throws DataRuleException, DataErrorException;

}
