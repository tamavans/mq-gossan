package es.gossan.mq.it.thirdparties.ptv.movil.connector;

import es.gossan.it.telecom.ptv.model.security.PTVAuth;
import es.gossan.it.telecom.ptv.model.security.PTVCredential;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface PTVAuthenticationService {

    PTVCredential login() throws DataErrorException;

    PTVAuth getAuth();
}
