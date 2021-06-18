package es.gossan.mq.it.thirdparties.masmovil.connector;

import es.gossan.mq.it.data.exception.DataErrorException;

public interface AuthenticationService {

    String login() throws DataErrorException;
}
