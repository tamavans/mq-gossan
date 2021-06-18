package es.gossan.mq.it.thirdparties.finetwork.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.finetwork.client.ApiClient;
import es.gossan.it.finetwork.client.ApiException;
import es.gossan.it.finetwork.client.api.TokenApi;
import es.gossan.it.finetwork.client.model.TokenLoginRequest;
import es.gossan.it.finetwork.client.model.TokenLoginResponse;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements AuthenticationService {

    private long maxTimeSession = -1;

    private String usr = "";
    private String pwd = "";

    private String sessionToken;
    private long expired = -1;

    private TokenApi tokenApi = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd) {
        this.usr = usr;
        this.pwd = pwd;
        tokenApi = new TokenApi(new ApiClient().setBasePath(url).setDebugging(false).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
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
            TokenLoginRequest tokenLoginRequest = new TokenLoginRequest();
            tokenLoginRequest.setEmail(usr);
            tokenLoginRequest.setPassword(pwd);
            TokenLoginResponse response = tokenApi.apiV1TokenPost(tokenLoginRequest);
            sessionToken = response.getAccessToken();
            maxTimeSession = response.getExpiresIn().longValue();

        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
        return sessionToken;
    }

}
