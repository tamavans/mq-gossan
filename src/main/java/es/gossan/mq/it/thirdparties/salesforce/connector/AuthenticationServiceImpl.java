package es.gossan.mq.it.thirdparties.salesforce.connector;

import es.gossan.it.salesforce.client.LoginService;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.UsersApi;
import es.gossan.it.salesforce.client.model.AutenticationRequestDTO;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements SalesforceAuthenticationConnector {

    private static final int MAX_TIME_ALIVE = 60_000 * 30; // 30 minutos en milisegundos

    private String url;
    private String usr;
    private String pwd;
    private String clienteId;
    private String clienteSecret;

    private TokenDTO token = null;
    private long expired = -1;

    public AuthenticationServiceImpl(String url, String usr, String pwd, String clienteId, String clienteSecret) {
        this.url = url;
        this.usr = usr;
        this.pwd = pwd;
        this.clienteId = clienteId;
        this.clienteSecret = clienteSecret;
    }

    public TokenDTO login() throws DataErrorException {
        if (token == null || isExpired())
            doLogin();

        return token;
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private void doLogin() throws DataErrorException {
        try {
            token = null;

            LoginService authenticationServices = new UsersApi(url);

            token = authenticationServices.login(new AutenticationRequestDTO(usr, pwd, clienteId, clienteSecret));

            expired = System.currentTimeMillis() + MAX_TIME_ALIVE - (1000 * 30);
        } catch (SalesForceDataException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
    }
}
