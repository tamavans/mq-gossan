package es.gossan.mq.it.thirdparties.ptv.rest.movil.connector;

import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteGetClienteResponse;
import es.gossan.mq.it.data.exception.DataErrorException;

public interface PTVRestMovilAuthenticationService {

    ClienteGetClienteResponse login() throws DataErrorException;

    String getUrl();

    String getUsr();

    String getPwd();

    String getToken();

    String getContratoProvisional();

    String getContratoOficial();
}
