package es.gossan.mq.it.thirdparties.salesforce.connector;

import es.gossan.it.salesforce.client.LoginService;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.UsersApi;
import es.gossan.it.salesforce.client.model.AutenticationRequestDTO;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements SalesforceAuthenticationConnector {

    private long maxTimeSession = -1;
    private String usr = "";
    private String pwd = "";
    private String clienteId = "";
    private String clienteSecret = "";
    private TokenDTO token = null;
    private long expired = -1;
    private LoginService authenticationServices = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd, String clienteId, String clienteSecret) {
        this.usr = usr;
        this.pwd = pwd;
        this.clienteId = clienteId;
        this.clienteSecret = clienteSecret;
        authenticationServices = new UsersApi(url);
    }

    public TokenDTO login() throws DataErrorException {
        if (token == null || isExpired()) {
            token = requestApiLogin();
            expired = System.currentTimeMillis() + (maxTimeSession - 30) * 1000;
        }
        return token;
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private TokenDTO requestApiLogin() throws DataErrorException {
        TokenDTO authToken = null;
        try {
            authToken = authenticationServices.login(new AutenticationRequestDTO(usr, pwd, clienteId, clienteSecret));
            maxTimeSession = 300;
        } catch (SalesForceDataException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
        return authToken;
    }

}
