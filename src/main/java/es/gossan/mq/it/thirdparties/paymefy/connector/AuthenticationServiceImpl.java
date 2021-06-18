package es.gossan.mq.it.thirdparties.paymefy.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.paymefy.client.ApiClient;
import es.gossan.it.paymefy.client.ApiException;
import es.gossan.it.paymefy.client.api.UsersApi;
import es.gossan.it.paymefy.client.model.AutenticacionRequestDTO;
import es.gossan.it.paymefy.client.model.TokenDTO;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements AuthenticationService {

    private long maxTimeSession = -1;

    private String usr = "";
    private String pwd = "";

    private String sessionToken;
    private long expired = -1;

    private UsersApi tokenApi = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd) {
        this.usr = usr;
        this.pwd = pwd;
        tokenApi = new UsersApi(new ApiClient().setBasePath(url).setDebugging(true).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
    }

    public String login() throws DataErrorException {
        if (StringUtils.isBlank(sessionToken) || isExpired()) {
            sessionToken = requestApiLogin();
            expired = System.currentTimeMillis() + (maxTimeSession - 300) * 1000;
        }
        return sessionToken;
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private String requestApiLogin() throws DataErrorException {
        String sessionToken = null;

        try {
            AutenticacionRequestDTO autenticacionRequest = new AutenticacionRequestDTO();
            autenticacionRequest.setClient_id(usr);
            autenticacionRequest.setCliente_secret(pwd);
            TokenDTO token = tokenApi.login(autenticacionRequest);
            sessionToken = token.getToken_type() + " " + token.getAccess_token();
            maxTimeSession = token.getExpires_in().longValue();

        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
        return sessionToken;
    }

}
