package es.gossan.mq.it.thirdparties.ptv.fijo.connector;

import es.gossan.it.telecom.ptv.fijo.client.model.Auth;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface PTVFijoAuthenticationService {

    Auth getAuth();

    String getIdCliente() throws DataErrorException;
}
