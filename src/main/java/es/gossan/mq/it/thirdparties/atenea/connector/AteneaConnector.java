package es.gossan.mq.it.thirdparties.atenea.connector;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface AteneaConnector {
    void dismissSubscriber(AbonadosCCDTO subscriber) throws DataErrorException;

    void updateCustomer(ClienteCCDTO customer) throws DataErrorException;
}
