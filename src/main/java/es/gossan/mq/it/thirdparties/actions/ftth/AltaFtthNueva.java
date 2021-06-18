package es.gossan.mq.it.thirdparties.actions.ftth;

import java.util.Optional;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public interface AltaFtthNueva {

    Optional<String> crear(FtthAPIConnector serviceFtthConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException;

}
