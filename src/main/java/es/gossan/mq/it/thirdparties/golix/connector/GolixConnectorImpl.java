package es.gossan.mq.it.thirdparties.golix.connector;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.GolixStatusEnum;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.app.pr.ServicioGolixPRDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.golix.client.ApiException;
import es.gossan.it.golix.client.api.ControllerRestClienteApi;
import es.gossan.it.golix.client.api.ControllerRestFelixApi;
import es.gossan.it.golix.client.api.ControllerRestOrquestadorApi;
import es.gossan.it.golix.client.model.Cliente;
import es.gossan.it.golix.client.model.ClienteDTO;
import es.gossan.it.golix.client.model.DeviceConfiguration;
import es.gossan.it.golix.client.model.Hogare;
import es.gossan.it.golix.client.model.LineDTO;
import es.gossan.it.golix.client.model.ProductPackageTemplateDTO;
import es.gossan.it.golix.client.model.ReservaOrquestador;
import es.gossan.it.golix.client.model.TemplateConfig;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.golix.actions.ServiciosContratablesGolix;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.service.FtthAPIConnector;

public class GolixConnectorImpl implements FtthAPIConnector {

    private static final int TIMEOUT = 1_000 * 60 * 5; // Minutes
    private static final String TOKEN_ID_SEPARATOR = "#";
    private static final String TECHNOLOGY_VOIP = "VOIP";

    @Autowired
    protected AbonadosCCService abonadosCCService;

    private ServiciosContratablesGolix serviciosContratables;
    private GolixAuthenticationConnector authenticationService;
    private ControllerRestClienteApi controllerRestClienteApi;
    private ControllerRestOrquestadorApi controllerRestOrquestadorApi;
    private ControllerRestFelixApi controllerRestFelixApi;

    public GolixConnectorImpl(//
            String url, //
            ServiciosContratablesGolix serviciosContratables, //
            GolixAuthenticationConnector authenticationService) {

        this(url, serviciosContratables, authenticationService, null, null, null);
    }

    public GolixConnectorImpl(//
            String url, //
            ServiciosContratablesGolix serviciosContratables, //
            GolixAuthenticationConnector authenticationService, //
            ControllerRestClienteApi controllerRestClienteApi, //
            ControllerRestOrquestadorApi controllerRestOrquestadorApi, //
            ControllerRestFelixApi controllerRestFelixApi) {

        this.serviciosContratables = serviciosContratables;
        this.authenticationService = authenticationService;

        if (controllerRestClienteApi != null) {
            this.controllerRestClienteApi = controllerRestClienteApi;
        } else {
            this.controllerRestClienteApi = new ControllerRestClienteApi();
            this.controllerRestClienteApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
        }

        if (controllerRestOrquestadorApi != null) {
            this.controllerRestOrquestadorApi = controllerRestOrquestadorApi;
        } else {
            this.controllerRestOrquestadorApi = new ControllerRestOrquestadorApi();
            this.controllerRestOrquestadorApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
        }

        if (controllerRestFelixApi != null) {
            this.controllerRestFelixApi = controllerRestFelixApi;
        } else {
            this.controllerRestFelixApi = new ControllerRestFelixApi();
            this.controllerRestFelixApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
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
        Map<Long, ServicioGolixPRDTO> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratables.serviciosDisponibles();
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (serviciosDisponibles.containsKey(servicio.getServicio().getId()))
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
    public boolean existsSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            GolixStatusEnum golixStatus = provisionStatus(generarIdExterno(abonado));
            return golixStatus == GolixStatusEnum.RESERVATION_OK || golixStatus == GolixStatusEnum.CONFIRMED_OK;
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public Optional<String> updateSuscription(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            GolixStatusEnum golixStatus = provisionStatus(generarIdExterno(abonado));

            if (golixStatus == GolixStatusEnum.CONFIRMED_OK) {
                ClienteDTO clienteDto = new ClienteDTO();

                clienteDto.setIdExterno(generarIdExterno(abonado));

                controllerRestClienteApi.getApiClient().setApiKey(authenticationService.login());

                List<Cliente> listCliente = controllerRestClienteApi.buscarClientesUsingPOST(clienteDto);

                if (listCliente == null || listCliente.isEmpty()) {
                    throw new DataErrorException("No se ha encontrado el cliente en Golix");
                }

                if (listCliente.size() > 1) {
                    throw new DataErrorException("Se ha econtrado más de un cliente en Golix para el mismo identificador");
                }

                DeviceConfiguration deviceConfiguration = new DeviceConfiguration();
                Optional<TemplateConfig> optionalTemplateConfig = searchTemplate(abonado);

                if (!optionalTemplateConfig.isPresent())
                    throw new DataErrorException("Plantilla no configurada");

                deviceConfiguration.setCustom1(optionalTemplateConfig.get().isCustom1());
                deviceConfiguration.setCustom2(optionalTemplateConfig.get().isCustom2());
                deviceConfiguration.setCustom3(optionalTemplateConfig.get().isCustom3());
                deviceConfiguration.setCatv(optionalTemplateConfig.get().isServiceCATV());
                deviceConfiguration.setIptv(optionalTemplateConfig.get().isServiceIPTV());
                deviceConfiguration.setVoip(optionalTemplateConfig.get().isServiceVoIp());
                deviceConfiguration.setTemplate(optionalTemplateConfig.get().getTemplate());

                if (deviceConfiguration.isVoip().equals(Boolean.TRUE)) {
                    if (abonado.getSubscribersChild().isEmpty()) {
                        throw new DataRuleException("Tiene que crear los abonados de telefonía que corresponda asociados a este abonado");
                    } else {
                        List<ProductPackageTemplateDTO> listPlantillasVoip = plantillasVoip();
                        ProductPackageTemplateDTO plantillaVoip = null;

                        for (ProductPackageTemplateDTO plantillaVoipLoop : listPlantillasVoip) {
                            if (plantillaVoipLoop.getNumberOfLines().equals(abonado.getSubscribersChild().size())) {
                                plantillaVoip = plantillaVoipLoop;
                                break;
                            }
                        }

                        if (plantillaVoip == null) {
                            throw new DataErrorException("No se ha encontrado la plantilla Voip para el abonado " + abonado.getId());
                        }

                        deviceConfiguration.setVoipTemplate(plantillaVoip.getId());
                        deviceConfiguration.setLinesVoip(new ArrayList<>());

                        LineDTO linea;

                        for (AbonadosCCDTO subscribeChildLoop : abonado.getSubscribersChild()) {

                            if (subscribeChildLoop.getFecBaja() == null //
                                    && subscribeChildLoop.getCodProvision() != null //
                                    && subscribeChildLoop.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {

                                if (!UtilsEnum.instance.esTelefonoFijo(subscribeChildLoop.getTxtTerminal()))
                                    throw new DataRuleException("El identificador de abonado " + subscribeChildLoop.getTxtTerminal()
                                            + " no es un número de teléfono fijo");

                                linea = new LineDTO();
                                linea.setCli(subscribeChildLoop.getTxtTerminal());
                                linea.setDialContext(subscribeChildLoop.getAbonadoGolixVoip().getDialContext());
                                linea.setMailboxActive(subscribeChildLoop.getAbonadoGolixVoip().isBmailboxActive());
                                linea.setMailboxPassword(subscribeChildLoop.getAbonadoGolixVoip().getMailboxPassword());
                                linea.setExternalSipProxyId(subscribeChildLoop.getAbonadoGolixVoip().getExternalSipProxyId());
                                linea.setSipDomain(subscribeChildLoop.getAbonadoGolixVoip().getSipDomain());
                                linea.setSipPassword(subscribeChildLoop.getAbonadoGolixVoip().getSipPassword());
                                linea.setSipUsername(subscribeChildLoop.getAbonadoGolixVoip().getSipUsername());
                                linea.setRtpInterface(subscribeChildLoop.getAbonadoGolixVoip().getRtpInterface());

                                deviceConfiguration.getLinesVoip().add(linea);
                            }
                        }

                        if (deviceConfiguration.getLinesVoip().isEmpty()) {
                            throw new DataRuleException(
                                    "Tiene que crear los abonados de telefonía que corresponda asociados a este abonado estableciendo la provisión Golix VOIP");
                        }
                    }
                }

                deviceConfiguration.setCliente(listCliente.get(0));

                controllerRestOrquestadorApi.getApiClient().setApiKey(authenticationService.login());

                controllerRestOrquestadorApi.cambioServicioUsingPOST(deviceConfiguration);

                // Establezco la fecha de instalación de los abonados hijos si no están instalados
                if (deviceConfiguration.isVoip().equals(Boolean.TRUE) && !abonado.getSubscribersChild().isEmpty()) {
                    for (AbonadosCCDTO subscribeChildLoop : abonado.getSubscribersChild()) {

                        if (subscribeChildLoop.getFecInstalacion() == null //
                                && subscribeChildLoop.getCodProvision() != null //
                                && subscribeChildLoop.getCodProvision() == ProvisionEnum.GOLIX_VOIP.getValue()) {

                            AbonadosCCDTO abonadoModify = abonadosCCService.findById(subscribeChildLoop);
                            abonadoModify.setFecInstalacion(UtilsEnum.instance.limpiarFecha(new Date()));
                            abonadoModify.setPropagateMQ(false);
                            abonadosCCService.modify(abonadoModify);
                        }
                    }
                }
            }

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
        Map<Long, ServicioGolixPRDTO> serviciosDisponibles = serviciosContratables.serviciosDisponibles();

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(servicioContratado.getServicio().getId())) {
                TemplateConfig templateConfig = new TemplateConfig();

                templateConfig.setServiceCATV(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getbCatv());
                templateConfig.setServiceIPTV(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getbIptv());
                templateConfig.setServiceVoIp(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getbVoip());
                templateConfig.setTemplate(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getTemplate());

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom1() == null)
                    templateConfig.setCustom1(false);
                else
                    templateConfig.setCustom1(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom1() == 1);

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom2() == null)
                    templateConfig.setCustom2(false);
                else
                    templateConfig.setCustom2(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom2() == 1);

                if (serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom3() == null)
                    templateConfig.setCustom3(false);
                else
                    templateConfig.setCustom3(serviciosDisponibles.get(servicioContratado.getServicio().getId()).getCustom3() == 1);

                return Optional.of(templateConfig);
            }
        }

        return Optional.empty();
    }

    private List<ProductPackageTemplateDTO> plantillasVoip() throws ApiException, DataErrorException {
        controllerRestFelixApi.getApiClient().setApiKey(authenticationService.login());
        List<ProductPackageTemplateDTO> listPlantillas = controllerRestFelixApi.obtenerProductPackageTemplateUsingGET();
        List<ProductPackageTemplateDTO> listPlantillasVoip = new ArrayList<>();

        for (ProductPackageTemplateDTO plantillaLoop : listPlantillas) {
            if (StringUtils.equalsIgnoreCase(TECHNOLOGY_VOIP, plantillaLoop.getTechnology())) {
                listPlantillasVoip.add(plantillaLoop);
            }
        }

        return listPlantillasVoip;
    }

    private GolixStatusEnum provisionStatus(String idExterno) throws ApiException, DataErrorException {
        ClienteDTO clienteDto = new ClienteDTO();
        clienteDto.setIdExterno(idExterno);

        controllerRestClienteApi.getApiClient().setApiKey(authenticationService.login());

        List<Cliente> listClientes = controllerRestClienteApi.buscarClientesUsingPOST(clienteDto);

        if (listClientes != null && !listClientes.isEmpty() && listClientes.size() == 1) {

            if (listClientes.get(0).getStatusOptare().equals("0") && listClientes.get(0).getStatusAlea().equals("0")) {
                return GolixStatusEnum.RESERVATION_EMPTY;
            } else if (listClientes.get(0).getStatusOptare().equals("0") && listClientes.get(0).getStatusAlea().equals("1")) {
                return GolixStatusEnum.RGW_OK;
            } else if (listClientes.get(0).getStatusOptare().equals("1")) {
                return GolixStatusEnum.RESERVATION_OK;
            } else if (listClientes.get(0).getStatusOptare().equals("2") && listClientes.get(0).getStatusAlea().equals("1")) {
                return GolixStatusEnum.CONFIRMED_OK;
            } else if (listClientes.get(0).getStatusOptare().equals("2") && !listClientes.get(0).getStatusAlea().equals("1")) {
                return GolixStatusEnum.ERROR;
            }
        }

        return null;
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

    @Override
    public void unsubscribeSuscription(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            ClienteDTO clienteDto = new ClienteDTO();

            clienteDto.setIdExterno(generarIdExterno(abonado));

            controllerRestClienteApi.getApiClient().setApiKey(authenticationService.login());

            List<Cliente> listCliente = controllerRestClienteApi.buscarClientesUsingPOST(clienteDto);

            if (listCliente == null || listCliente.isEmpty()) {
                throw new DataErrorException("No se ha encontrado el cliente en Golix");
            }

            if (listCliente.size() > 1) {
                throw new DataErrorException("Se ha econtrado más de un cliente en Golix para el mismo identificador");
            }

            GolixStatusEnum golixStatus = provisionStatus(generarIdExterno(abonado));

            if (golixStatus != null) {
                controllerRestOrquestadorApi.getApiClient().setApiKey(authenticationService.login());

                if (golixStatus.equals(GolixStatusEnum.CONFIRMED_OK)) {
                    controllerRestOrquestadorApi.bajaServicioUsingDELETE(listCliente.get(0).getId().toString());
                    controllerRestOrquestadorApi.cancelarReservaUsingPOST(listCliente.get(0).getId().toString());
                } else if (golixStatus.equals(GolixStatusEnum.RESERVATION_OK)) {
                    controllerRestOrquestadorApi.cancelarReservaUsingPOST(listCliente.get(0).getId().toString());
                }
            }
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

}