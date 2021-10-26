package es.gossan.mq.it.thirdparties.ptv.rest.movil.connector;

import es.gossan.it.telecom.ptv.rest.movil.client.ApiException;
import es.gossan.it.telecom.ptv.rest.movil.client.api.ClienteApi;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteGetClienteResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteGetclienteBody;
import es.gossan.mq.it.data.exception.DataErrorException;

public class PTVRestMovilAuthenticationServiceImpl implements PTVRestMovilAuthenticationService {

    private String url;
    private String usr;
    private String pwd;
    private String token;
    private String contratoProvisional;
    private String contratoOficial;
    private ClienteGetClienteResponse cliente;

    private ClienteApi clienteApi;

    public PTVRestMovilAuthenticationServiceImpl(String url, String usr, String pwd, String token, String contratoProvisional,
            String contratoOficial) {
        this.url = url;
        this.usr = usr;
        this.pwd = pwd;
        this.token = token;
        this.contratoProvisional = contratoProvisional;
        this.contratoOficial = contratoOficial;

        clienteApi = new ClienteApi();
        clienteApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false);
    }

    @Override
    public ClienteGetClienteResponse login() throws DataErrorException {
        if (cliente == null) {
            cliente = requestApiLogin();
        }
        return cliente;
    }

    private ClienteGetClienteResponse requestApiLogin() throws DataErrorException {
        try {
            ClienteGetclienteBody clienteGetClienteBody = new ClienteGetclienteBody();
            clienteGetClienteBody.setNif(usr);

            cliente = clienteApi.getCliente(clienteGetClienteBody, pwd, usr, token);

            return cliente;
        } catch (ApiException e) {
            throw new DataErrorException(e);
        }
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public String getUsr() {
        return usr;
    }

    @Override
    public String getPwd() {
        return pwd;
    }

    @Override
    public String getToken() {
        return token;
    }

    @Override
    public String getContratoProvisional() {
        return contratoProvisional;
    }

    @Override
    public String getContratoOficial() {
        return contratoOficial;
    }
}
