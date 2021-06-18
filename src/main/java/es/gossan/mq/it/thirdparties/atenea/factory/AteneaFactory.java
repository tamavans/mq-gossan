package es.gossan.mq.it.thirdparties.atenea.factory;

import java.util.Optional;

import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.atenea.connector.AteneaConnector;

public interface AteneaFactory {

    AteneaConnector getConnector(Optional<Long> domain) throws DataErrorException;
}
