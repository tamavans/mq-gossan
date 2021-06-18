package es.gossan.mq.it.thirdparties.ptv.fijo.connector;

import org.apache.commons.lang3.StringUtils;

import es.gossan.it.telecom.ptv.fijo.client.ApiException;
import es.gossan.it.telecom.ptv.fijo.client.api.ContratosApi;
import es.gossan.it.telecom.ptv.fijo.client.model.Auth;
import es.gossan.it.telecom.ptv.fijo.client.model.RegistroContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestGetContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseGetContrato;
import es.gossan.mq.it.data.exception.DataErrorException;

public class PTVFijoAuthenticationServiceImpl implements PTVFijoAuthenticationService {

    private Auth auth;
    private ContratosApi contratosApi;
    private String idCliente; // tercero

    public PTVFijoAuthenticationServiceImpl(String url, String usr, String pwd, String token) {
        auth = new Auth(usr, pwd, token);

        contratosApi = new ContratosApi();
        contratosApi.getApiClient().setBasePath(url).setDebugging(true);
    }

    @Override
    public String getIdCliente() throws DataErrorException {
        if (StringUtils.isBlank(idCliente)) {
            requestApiGetIdCliente();
        }
        return idCliente;
    }

    private void requestApiGetIdCliente() throws DataErrorException {
        try {
            /*
             * Dado que no existe un login real, vamos a obtener el idCliente en el login y lo obtendremos del listado de contratos.
             */
            RequestGetContrato requestGetContrato = new RequestGetContrato();

            requestGetContrato.setUsername(auth.getUser());
            requestGetContrato.setPassword(auth.getPass());

            ResponseGetContrato responseGetContrato = contratosApi.getContratos(requestGetContrato, auth);

            for (RegistroContrato iRegistro : responseGetContrato.getRegistro()) {
                if (StringUtils.isBlank(idCliente)) {
                    idCliente = iRegistro.getTercero();
                } else {
                    if (!idCliente.equals(iRegistro.getTercero())) {
                        throw new DataErrorException("Existentes contratos con diferente valor de tercero");
                    }
                }
            }
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    @Override
    public Auth getAuth() {
        return auth;
    }
}
