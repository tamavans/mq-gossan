package es.gossan.mq.it.thirdparties.opencable.connector;

import es.gossan.mq.it.data.exception.DataErrorException;

public interface AuthenticationService {

    String login() throws DataErrorException;
}
