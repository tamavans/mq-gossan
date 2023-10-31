package es.gossan.mq.it.thirdparties.paymefy.connector;

import es.gossan.mq.it.data.exception.DataErrorException;

/**
 * @deprecated Cuando Parlem deje de usar la versión legacy de Paymefy se puede eliminar
 */
@Deprecated
public interface AuthenticationService {

    String login() throws DataErrorException;
}
