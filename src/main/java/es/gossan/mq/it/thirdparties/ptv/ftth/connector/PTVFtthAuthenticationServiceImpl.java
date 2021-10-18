package es.gossan.mq.it.thirdparties.ptv.ftth.connector;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import es.gossan.it.telecom.ptv.ftth.client.api.SubscripcionesApi;
import es.gossan.it.telecom.ptv.ftth.client.model.Auth;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestGetSuscriptions;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseGetSuscriptions;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseGetSuscriptions.Subscription;

public class PTVFtthAuthenticationServiceImpl implements PTVFtthAuthenticationService {

    private static final Logger LOGGER = LogManager.getLogger(PTVFtthAuthenticationServiceImpl.class);

    private String url;
    private Auth auth;
    private String contrato;

    public PTVFtthAuthenticationServiceImpl(String url, String user, String passwd, String token) {
        this.url = url;
        auth = new Auth(user, passwd, token);
    }

    public String getContrato() {
        if (StringUtils.isBlank(contrato)) {
            requestApiGetContrato();
        }
        return contrato;
    }

    private void requestApiGetContrato() {
        try {
            SubscripcionesApi subscripcionesApi = new SubscripcionesApi();
            subscripcionesApi.getApiClient().setBasePath(url);

            RequestGetSuscriptions requestGetSuscriptions = new RequestGetSuscriptions();

            requestGetSuscriptions.setUsername(auth.getUsername());
            requestGetSuscriptions.setPassword(auth.getPassword());

            ResponseGetSuscriptions responseGetContrato = subscripcionesApi.getSuscriptions(requestGetSuscriptions, auth);

            for (Subscription iRegistro : responseGetContrato.getSubscriptions()) {
                if (StringUtils.isBlank(contrato)) {
                    contrato = iRegistro.getContrato();
                } else {
                    if (!contrato.equals(iRegistro.getContrato())) {
                        LOGGER.error("Existentes suscripciones con diferente valor de contrato");
                        contrato = null;
                        break;
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    public String getUrl() {
        return url;
    }

    public Auth getAuth() {
        return auth;
    }
}
