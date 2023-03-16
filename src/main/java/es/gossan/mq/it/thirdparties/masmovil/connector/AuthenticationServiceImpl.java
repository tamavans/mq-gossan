package es.gossan.mq.it.thirdparties.masmovil.connector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.squareup.okhttp.logging.HttpLoggingInterceptor;
import com.squareup.okhttp.logging.HttpLoggingInterceptor.Level;

import es.gossan.it.masmovil.client.Configuration;
import es.gossan.it.masmovil.client.api.AuthenticationApi;
import es.gossan.it.masmovil.client.model.AuthenSIdResponse;
import es.gossan.it.masmovil.client.model.LoginRequest;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;

public class AuthenticationServiceImpl implements AuthenticationService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final int MAX_TIME_ALIVE = 60_000 * 60; // 60 minutos en milisegundos
    private static final int CONNECTION_TIMEOUT = 60_000 * 15; // 15 minutos en milisegundos

    private String url;
    private String usr;
    private String pwd;
    private String domain;

    private AuthenSIdResponse authentication = null;
    private long expired = -1; // Milisegundos

    public AuthenticationServiceImpl(String url, String usr, String pwd, String domain) {
        this.url = url;
        this.usr = usr;
        this.pwd = pwd;
        this.domain = domain;
    }

    public String login() throws DataErrorException {
        if (authentication == null || isExpired())
            doLogin();

        if (authentication == null)
            return null;
        else
            return "Bearer " + authentication.getSessionId();
    }

    private boolean isExpired() {
        return expired < System.currentTimeMillis();
    }

    private void doLogin() throws DataErrorException {
        try {
            HttpLoggingInterceptor httpLoggingInterceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {

                @Override
                public void log(String message) {
                    if (logger.isDebugEnabled())
                        logger.debug(message);
                }
            });
            httpLoggingInterceptor.setLevel(Level.BODY);

            authentication = null;

            AuthenticationApi authenticationApi = new AuthenticationApi(
                    Configuration.getDefaultApiClient().setLoggingInterceptor(httpLoggingInterceptor).setBasePath(url).setDebugging(true)
                            .setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));

            authentication = authenticationApi.loginAPI((new LoginRequest()).username(usr).password(pwd), domain);

            expired = System.currentTimeMillis() + MAX_TIME_ALIVE - (1_000 * 30);
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
    }
}
