package es.gossan.mq.it.thirdparties.golix.connector;

import es.gossan.mq.it.data.exception.DataErrorException;

public interface GolixAuthenticationConnector {

    String login() throws DataErrorException;

    String getUrl();

    String getPerfil();
}
