package es.gossan.mq.it.thirdparties.golix.connector;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.PaqueteServicioGolixPRDTO;
import es.gossan.it.golix.client.ApiException;
import es.gossan.it.golix.client.api.ControllerRestClienteApi;
import es.gossan.it.golix.client.api.ControllerRestOrquestadorApi;
import es.gossan.it.golix.client.model.Cliente;
import es.gossan.it.golix.client.model.ClienteDTO;
import es.gossan.it.golix.client.model.Hogare;
import es.gossan.it.golix.client.model.ReservaOrquestador;
import es.gossan.it.golix.client.model.TemplateConfig;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.golix.actions.ServiciosContratablesGolix;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class GolixConnectorImpl implements FtthAPIConnector {

    private static final String TOKEN_ID_SEPARATOR = "#";

    private ServiciosContratablesGolix serviciosContratables;
    private GolixAuthenticationConnector authenticationService;
    private ControllerRestClienteApi controllerRestClienteApi;
    private ControllerRestOrquestadorApi controllerRestOrquestadorApi;

    public GolixConnectorImpl(//
            String url, //
            ServiciosContratablesGolix serviciosContratables, //
            GolixAuthenticationConnector authenticationService) {

        this(url, serviciosContratables, authenticationService, null, null);
    }

    public GolixConnectorImpl(//
            String url, //
            ServiciosContratablesGolix serviciosContratables, //
            GolixAuthenticationConnector authenticationService, //
            ControllerRestClienteApi controllerRestClienteApi, //
            ControllerRestOrquestadorApi controllerRestOrquestadorApi) {

        this.serviciosContratables = serviciosContratables;
        this.authenticationService = authenticationService;

        if (controllerRestClienteApi != null) {
            this.controllerRestClienteApi = controllerRestClienteApi;
        } else {
            this.controllerRestClienteApi = new ControllerRestClienteApi();
            this.controllerRestClienteApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false);
        }

        if (controllerRestOrquestadorApi != null) {
            this.controllerRestOrquestadorApi = controllerRestOrquestadorApi;
        } else {
            this.controllerRestOrquestadorApi = new ControllerRestOrquestadorApi();
            this.controllerRestOrquestadorApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false);
        }
    }

    @Override
    public Optional<String> getCustomerId(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            ClienteDTO cliente = new ClienteDTO();
            cliente.setIdExterno(generarIdExterno(abonado));

            controllerRestClienteApi.getApiClient().setApiKey(authenticationService.login());

            List<Cliente> listCliente = controllerRestClienteApi.buscarClientesUsingPOST(cliente);

            if (listCliente.isEmpty()) {
                return Optional.empty();
            } else {
                return Optional.of(listCliente.get(0).getId().toString());
            }
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public boolean existsCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        return getCustomerId(abonado).isPresent();
    }

    @Override
    public String createCustomer(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Cliente cliente = new Cliente();

            cliente.setNombre(abonado.getCliente().getTxtNombre());

            cliente.setApellidos("");

            if (StringUtils.isNoneBlank(abonado.getCliente().getTxtApellido()))
                cliente.setApellidos(cliente.getApellidos() + abonado.getCliente().getTxtApellido());

            cliente.setApellidos(cliente.getApellidos() + " ");

            if (StringUtils.isNoneBlank(abonado.getCliente().getTxtLastApellido()))
                cliente.setApellidos(cliente.getApellidos() + abonado.getCliente().getTxtLastApellido());

            cliente.setApellidos(cliente.getApellidos().trim());

            cliente.setIdExterno(generarIdExterno(abonado));

            if (StringUtils.isNoneBlank(abonado.getCliente().getTxtNumtelf1())) {
                cliente.setTelefonoContacto(abonado.getCliente().getTxtNumtelf1());
            } else if (StringUtils.isNoneBlank(abonado.getCliente().getTxtNumtelf2())) {
                cliente.setTelefonoContacto(abonado.getCliente().getTxtNumtelf2());
            }

            cliente.setHogar(new Hogare());
            cliente.getHogar().setIddomicilioto(abonado.getAbonadoGolix().getIdHogar());

            controllerRestClienteApi.getApiClient().setApiKey(authenticationService.login());

            cliente = controllerRestClienteApi.altaClienteUsingPOST(cliente);

            return cliente.getIdExterno();
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, Map<Long, List<PaqueteServicioGolixPRDTO>>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratables.serviciosDisponibles();
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (serviciosDisponibles.containsKey(servicio.getAbonado().getPaquete().getId())
                    && serviciosDisponibles.get(servicio.getAbonado().getPaquete().getId()).containsKey(servicio.getServicio().getId()))
                return true;
        }
        return false;
    }

    @Override
    public Optional<String> createSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            ReservaOrquestador reservaOrquestador = new ReservaOrquestador();

            reservaOrquestador.setCliente(new Cliente());

            Optional<String> optionalStrcliente = getCustomerId(abonado);

            if (!optionalStrcliente.isPresent())
                throw new DataErrorException("Cliente no encontrado en Golix");

            reservaOrquestador.getCliente().setId(Integer.parseInt(optionalStrcliente.get()));
            reservaOrquestador.setSerialNumber(abonado.getAbonadoGolix().getSerialNumber());

            Optional<TemplateConfig> optionalTemplateConfig = searchTemplate(abonado);

            if (!optionalTemplateConfig.isPresent())
                throw new DataErrorException("Plantilla no configurada");

            reservaOrquestador.setTemplate(optionalTemplateConfig.get());

            controllerRestOrquestadorApi.getApiClient().setApiKey(authenticationService.login());

            controllerRestOrquestadorApi.crearReservaTemplateConfigdUsingPOST(reservaOrquestador);

            return Optional.empty();
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    @Override
    public Optional<FtthInfo> statusService(FtthInfo filter) throws DataErrorException {
        return Optional.empty();
    }

    private Optional<TemplateConfig> searchTemplate(AbonadosCCDTO abonado) throws DataRuleException, DataErrorException {

        Map<Long, Map<Long, List<PaqueteServicioGolixPRDTO>>> paqueteServiciosDisponibles = serviciosContratables.serviciosDisponibles();
        Map<Long, List<PaqueteServicioGolixPRDTO>> serviciosDisponibles;

        if (paqueteServiciosDisponibles.containsKey(abonado.getPaquete().getId()))
            serviciosDisponibles = paqueteServiciosDisponibles.get(abonado.getPaquete().getId());
        else
            return Optional.empty();

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(servicioContratado.getServicio().getId())) {
                TemplateConfig templateConfig = new TemplateConfig();

                templateConfig.setServiceCATV(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getbCatv());
                templateConfig.setServiceIPTV(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getbIptv());
                templateConfig.setServiceVoIp(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getbVoip());
                templateConfig.setTemplate(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getTemplate());

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom1() == null)
                    templateConfig.setCustom1(false);
                else
                    templateConfig.setCustom1(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom1() == 1);

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom2() == null)
                    templateConfig.setCustom2(false);
                else
                    templateConfig.setCustom2(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom2() == 1);

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom3() == null)
                    templateConfig.setCustom3(false);
                else
                    templateConfig.setCustom3(serviciosDisponibles.get(servicioContratado.getServicio().getId()).get(0).getCustom3() == 1);

                return Optional.of(templateConfig);
            }
        }

        return Optional.empty();
    }

    private String generarIdExterno(AbonadosCCDTO abonado) {
        return new StringBuilder(authenticationService.getPerfil()).append(TOKEN_ID_SEPARATOR).append(abonado.getId()).toString();
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO cliente) throws DataErrorException {
        return Optional.empty();
    }

    @Override
    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {
        return StringUtils.EMPTY;
    }

    @Override
    public boolean existsCustomer(ClienteCCDTO cliente) throws DataErrorException {
        return false;
    }

}