package es.gossan.mq.it.thirdparties.masmovil.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.masmovil.client.ApiClient;
import es.gossan.it.masmovil.client.ApiException;
import es.gossan.it.masmovil.client.api.AuthenticationApi;
import es.gossan.it.masmovil.client.model.AuthenSIdResponse;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements AuthenticationService {

    private static final long MAX_TIME = 60_000 * 60 * 2; // 2h

    private String usr = "";
    private String pwd = "";
    private String domain = "";

    private String sessionToken;
    private long expired = -1;

    private AuthenticationApi apilogin = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd, String domain) {
        this.usr = usr;
        this.pwd = pwd;
        this.domain = domain;
        apilogin = new AuthenticationApi(new ApiClient(url));
    }

    public String login() throws DataErrorException {
        if (StringUtils.isBlank(sessionToken) || isExpired()) {
            sessionToken = requestApiLogin();
            expired = System.currentTimeMillis() + MAX_TIME;
        }
        return sessionToken;
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private String requestApiLogin() throws DataErrorException {
        String sessionToken = null;

        try {
            AuthenSIdResponse response = apilogin.loginAPI(usr, pwd, domain);
            sessionToken = "Bearer " + response.getSessionId();

        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
        return sessionToken;
    }

}
