package es.gossan.mq.it.thirdparties.actions;

import java.util.Optional;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public interface AltaLineaPortabilidad {

    Optional<String> crear(PhoneAPIConnector servicePhoneConnector, ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataRuleException, DataErrorException, RelaunchMessageException;
}
