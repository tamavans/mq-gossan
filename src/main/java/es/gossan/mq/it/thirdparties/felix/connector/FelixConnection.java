package es.gossan.mq.it.thirdparties.felix.connector;

import java.io.Serializable;

import es.gossan.common.dto.app.ge.direccion.DireccionCCDTO;
import es.gossan.common.dto.app.pr.FelixPRDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;

public interface FelixConnection extends Serializable {

    boolean isShareConn(FelixPRDTO conn);

    FelixPRDTO getConnection() throws DataErrorException;

    FelixPRDTO getConnection(DireccionCCDTO direccion) throws DataErrorException, DataRuleException;

}
