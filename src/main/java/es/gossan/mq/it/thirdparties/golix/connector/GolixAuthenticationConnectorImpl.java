package es.gossan.mq.it.thirdparties.golix.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.golix.client.Configuration;
import es.gossan.it.golix.client.api.ControllerRestLoginApi;
import es.gossan.it.golix.client.model.AuthenticationRequest;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;

public class GolixAuthenticationConnectorImpl implements GolixAuthenticationConnector {

    private long maxTimeSession = 10800; // Segundos. Información tomada del proyecto de Golix

    private String url = "";
    private String usr = "";
    private String pwd = "";
    private String perfil = "";

    private String sessionToken;
    private long expired = -1;

    private ControllerRestLoginApi controllerRestLoginApi = null;

    public GolixAuthenticationConnectorImpl(String url, String usr, String pwd, String perfil) {
        this.url = url;
        this.usr = usr;
        this.pwd = pwd;
        this.perfil = perfil;
        controllerRestLoginApi = new ControllerRestLoginApi(Configuration.getDefaultApiClient().setBasePath(url).setDebugging(false)
                .setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15).setVerifyingSsl(false));
    }

    @Override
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
        String sessionTokenLocal = null;

        try {
            AuthenticationRequest authenticationRequest = new AuthenticationRequest();
            authenticationRequest.setUsername(usr);
            authenticationRequest.setPassword(pwd);
            sessionTokenLocal = controllerRestLoginApi.createAuthenticationTokenUsingPOST(authenticationRequest).getToken();
            maxTimeSession = 0;
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
        return sessionTokenLocal;
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public String getPerfil() {
        return perfil;
    }
}
