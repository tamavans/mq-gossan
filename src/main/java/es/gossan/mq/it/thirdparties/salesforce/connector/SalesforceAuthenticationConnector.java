package es.gossan.mq.it.thirdparties.salesforce.connector;

import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface SalesforceAuthenticationConnector {

    TokenDTO login() throws DataErrorException;
}
