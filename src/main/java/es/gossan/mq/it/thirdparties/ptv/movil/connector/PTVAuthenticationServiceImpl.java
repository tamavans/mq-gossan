package es.gossan.mq.it.thirdparties.ptv.movil.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.telecom.ptv.PTVCredentialService;
import es.gossan.it.telecom.ptv.PTVCredentialServiceImpl;
import es.gossan.it.telecom.ptv.PTVException;
import es.gossan.it.telecom.ptv.model.security.PTVAuth;
import es.gossan.it.telecom.ptv.model.security.PTVCredential;
import es.gossan.mq.it.data.exception.DataErrorException;

public class PTVAuthenticationServiceImpl implements PTVAuthenticationService {

    private PTVAuth auth;
    private PTVCredential credential;
    private String contrato;

    private PTVCredentialService credentialService = null;

    public PTVAuthenticationServiceImpl(String url, String usrHttp, String pwdHttp, String usr, String pwd, String token, String contrato) {
        auth = new PTVAuth(usr, pwd, token);
        credentialService = new PTVCredentialServiceImpl(url, usrHttp, pwdHttp, auth);
        this.contrato = contrato;
    }

    public PTVCredential login() throws DataErrorException {
        if (credential == null) {
            credential = requestApiLogin();
        }
        return credential;
    }

    private PTVCredential requestApiLogin() throws DataErrorException {
        try {
            PTVCredential pTVCredential = credentialService.getCredential();

            if (StringUtils.isNotBlank(contrato))
                pTVCredential.setContract(contrato);

            return pTVCredential;
        } catch (PTVException apiEx) {
            throw new DataErrorException(apiEx.getMessage(), apiEx);
        }
    }

    public PTVAuth getAuth() {
        return auth;
    }

}
