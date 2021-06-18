package es.gossan.mq.it.thirdparties.opencable.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.opencable.client.ApiClient;
import es.gossan.it.opencable.client.ApiException;
import es.gossan.it.opencable.client.api.UsersApi;
import es.gossan.it.opencable.client.model.AutenticationRequest;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements AuthenticationService {

    private long maxTimeSession = -1;

    private String usr = "";
    private String pwd = "";

    private String sessionToken;
    private long expired = -1;

    private UsersApi usersApi = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd) {
        this.usr = usr;
        this.pwd = pwd;
        usersApi = new UsersApi(new ApiClient().setBasePath(url).setDebugging(false).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
    }

    public String login() throws DataErrorException {
        if (StringUtils.isBlank(sessionToken) || isExpired()) {
            sessionToken = requestApiLogin();
            expired = System.currentTimeMillis() + (maxTimeSession - 60) * 1000;
        }
        return sessionToken;
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private String requestApiLogin() throws DataErrorException {
        String sessionToken = null;

        try {
            AutenticationRequest autenticationRequest = new AutenticationRequest();
            autenticationRequest.setUser(usr);
            autenticationRequest.setPassword(pwd);
            sessionToken = "Bearer " + usersApi.login(autenticationRequest);
            maxTimeSession = 300;
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
        return sessionToken;
    }

}
