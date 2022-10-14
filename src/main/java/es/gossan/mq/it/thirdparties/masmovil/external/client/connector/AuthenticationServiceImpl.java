package es.gossan.mq.it.thirdparties.masmovil.external.client.connector;

import es.gossan.it.masmovil.externalclient.client.ApiException;
import es.gossan.it.masmovil.externalclient.client.Configuration;
import es.gossan.it.masmovil.externalclient.client.api.AccessApi;
import es.gossan.it.masmovil.externalclient.client.model.LoginRequest;
import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
import es.gossan.it.masmovil.externalclient.client.model.Request;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements MasmovilExternalClientAuthenticationConnector {

    private String url;
    private String usr;
    private String pwd;
    private String brandId;
    private String certificatePkcs12Pathname;
    private String certificatePkcs12Pwd;
    private String certificateCaPathname;

    private LoginResponse loginResponse = null;

    public AuthenticationServiceImpl(String url, String usr, String pwd, String brandId, String certificatePkcs12Pathname,
            String certificatePkcs12Pwd, String certificateCaPathname) {
        this.url = url;
        this.usr = usr;
        this.pwd = pwd;
        this.brandId = brandId;
        this.certificatePkcs12Pathname = certificatePkcs12Pathname;
        this.certificatePkcs12Pwd = certificatePkcs12Pwd;
        this.certificateCaPathname = certificateCaPathname;
    }

    @Override
    public LoginResponse login() throws DataErrorException {
        if (isExpired())
            doLogin();

        return loginResponse;
    }

    @Override
    public void logout() throws DataErrorException {
        try {
            if (loginResponse != null) {
                AccessApi accessApi = new AccessApi(url);
                Request request = new Request();
                request.setWsSessionId(loginResponse.getWsSessionId());
                accessApi.logout(request);
            }
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
    }

    private boolean isExpired() {
        // La fecha de expiración será un minuto antes
        return loginResponse == null || loginResponse.getExpirationDate().getTime() - (60 * 1000) < System.currentTimeMillis();
    }

    private void doLogin() throws DataErrorException {
        try {
            Configuration
                    .setDefaultHttpClient(Configuration.buildHttpsClient(certificatePkcs12Pathname, certificatePkcs12Pwd, certificateCaPathname));

            AccessApi accessApi = new AccessApi(url);

            LoginRequest loginRequest = new LoginRequest();

            loginRequest.setUserName(usr);
            loginRequest.setPass(pwd);
            loginRequest.setBrandID(brandId);

            loginResponse = accessApi.login(loginRequest);
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
    }

    public String getUrl() {
        return url;
    }
}
