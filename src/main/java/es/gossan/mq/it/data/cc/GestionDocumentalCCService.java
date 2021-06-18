package es.gossan.mq.it.data.cc;

import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.mq.it.data.BeGossanBasicService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface GestionDocumentalCCService extends BeGossanBasicService<GestionDocumentalCCDTO> {

    StreamDTO file(GestionDocumentalCCDTO dto) throws DataRuleException, DataErrorException;

}
