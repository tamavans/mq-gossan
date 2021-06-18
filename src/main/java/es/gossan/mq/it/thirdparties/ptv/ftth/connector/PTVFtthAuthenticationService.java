package es.gossan.mq.it.thirdparties.ptv.ftth.connector;

import es.gossan.it.telecom.ptv.ftth.client.model.Auth;

public interface PTVFtthAuthenticationService {

    Auth getAuth();

    String getUrl();

    String getContrato();
}
