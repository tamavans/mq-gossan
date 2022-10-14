package es.gossan.mq.it.thirdparties.masmovil.external.client.connector;

import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface MasmovilExternalClientAuthenticationConnector {

    LoginResponse login() throws DataErrorException;

    void logout() throws DataErrorException;

    String getUrl();
}
