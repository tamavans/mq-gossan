package es.gossan.mq.it.thirdparties.ptv.rest.movil.connector;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.app.pr.PTVMovilServicioTipoEnum;
import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.MimeTypes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.telecom.ptv.rest.movil.client.ApiException;
import es.gossan.it.telecom.ptv.rest.movil.client.api.ClienteApi;
import es.gossan.it.telecom.ptv.rest.movil.client.api.ContratosApi;
import es.gossan.it.telecom.ptv.rest.movil.client.api.LineasMovilesApi;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteGetClienteResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteGetclienteBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteSetClienteBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ClienteSetClienteResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ContratosGetDocumentationNamesBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ContratosUploadDocumentationBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.Linea;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasActivateBonusBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasActivateBonusResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasAdvancedFindBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasBonusForLineBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasBonusForLineResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasCambioTitularBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasCambioTitularResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasForzarCambioTarifaBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGestionPortabilidadesBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGestionPortabilidadesResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetBonosBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetBonusResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetGuardarLimiteRiesgoBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetLineasBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasGetLineasResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasRetryPortabilidadBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasRetryPortabilidadResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasSetLineaBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasSetLineaResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasUpdateTarifaBody;
import es.gossan.it.telecom.ptv.rest.movil.client.model.LineasUpdateTarifaResponse;
import es.gossan.it.telecom.ptv.rest.movil.client.model.ObjetoModelo;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.model.LineInfo.Action;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class PTVRestMovilConnectorImpl extends PhoneAPIConnector {

    @Autowired
    protected GSParamService gsParamService;

    private static final String ESTADO_PORTABILIDAD_CANCELADA = "C";
    private static final String ESTADO_PORTABILIDAD_RECHAZADA = "R";
    private static final String ESTADO_PORTABILIDAD_ACEPTADA = "A";

    private static final int TIMEOUT = 1_000 * 60 * 5; // Minutes

    private ServiciosContratablesPTV serviciosContratablesPTV;
    private PTVRestMovilAuthenticationService pTVAuthenticationService;
    private GestionDocumentalCCService gestionDocumentalCCService;
    private LineasMovilesApi lineasMovilesApi;
    private ContratosApi contratosApi;
    private ClienteApi clienteApi;

    public PTVRestMovilConnectorImpl(//
            String url, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVRestMovilAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this(url, serviciosContratablesPTV, pTVAuthenticationService, gestionDocumentalCCService, null, null, null);
    }

    public PTVRestMovilConnectorImpl(//
            String url, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVRestMovilAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService, //
            LineasMovilesApi lineasMovilesApi, //
            ContratosApi contratosApi, ClienteApi clienteApi) {

        this.serviciosContratablesPTV = serviciosContratablesPTV;
        this.pTVAuthenticationService = pTVAuthenticationService;
        this.gestionDocumentalCCService = gestionDocumentalCCService;

        if (lineasMovilesApi != null) {
            this.lineasMovilesApi = lineasMovilesApi;
        } else {
            this.lineasMovilesApi = new LineasMovilesApi();
            this.lineasMovilesApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
        }

        if (contratosApi != null) {
            this.contratosApi = contratosApi;
        } else {
            this.contratosApi = new ContratosApi();
            this.contratosApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
        }

        if (clienteApi != null) {
            this.clienteApi = clienteApi;
        } else {
            this.clienteApi = new ClienteApi();
            this.clienteApi.getApiClient().setBasePath(url).setDebugging(true).setVerifyingSsl(false).setConnectTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT).setWriteTimeout(TIMEOUT);
        }
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);
        try {
            if (attribute.isPresent()) {
                return Optional.of(attribute.get().getValue());
            } else {
                ClienteGetclienteBody clienteGetclienteBody = new ClienteGetclienteBody();

                clienteGetclienteBody.setNif(customer.getTxtIndfiscal());

                ClienteGetClienteResponse clienteGetClienteResponse = clienteApi.getCliente(clienteGetclienteBody, pTVAuthenticationService.getPwd(),
                        pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                if (clienteGetClienteResponse != null && clienteGetClienteResponse.getCod() != null) {
                    addCustomerAtributo(customer, Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID, clienteGetClienteResponse.getCod());
                    return Optional.of(clienteGetClienteResponse.getCod());
                } else {
                    return Optional.empty();
                }
            }
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> externalID = customer.getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);

        return (externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue()));
    }

    @Override
    public String createCustomer(ClienteCCDTO customer) throws DataErrorException {
        try {
            Optional<String> getCustomerId = getCustomerId(customer);

            if (getCustomerId.isPresent()) {
                return getCustomerId.get();
            }

            ClienteSetClienteBody clienteSetClienteBody = GetAccountRequest.from.customer(customer);

            clienteSetClienteBody.setTercero(pTVAuthenticationService.login().getCod());

            ClienteSetClienteResponse clienteSetClienteResponse = clienteApi.setCliente(clienteSetClienteBody, pTVAuthenticationService.getPwd(),
                    pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

            if (clienteSetClienteResponse == null || StringUtils.isBlank(clienteSetClienteResponse.getCodTercero())) {
                throw new DataErrorException("No se ha podido crear el cliente en PTV");
            }

            addCustomerAtributo(customer, Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID, clienteSetClienteResponse.getCodTercero());

            return clienteSetClienteResponse.getCodTercero();
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            Linea linea = linea(msisdn);

            boolean existeLinea = linea != null && StringUtils.isNotBlank(linea.getTelf());

            if (!existeLinea) {
                LineasGestionPortabilidadesResponse lineasGestionPortabilidadesResponse = findMsisdnEnGestionPortabilidad(msisdn);

                if (lineasGestionPortabilidadesResponse != null
                        && lineasGestionPortabilidadesResponse.getEstado().equalsIgnoreCase(ESTADO_PORTABILIDAD_ACEPTADA)) {
                    existeLinea = true;
                }
            }

            return existeLinea;
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioPTVMovilPRDTO>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratablesPTV.serviciosDisponibles();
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
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Optional<String> tarifaId = searchProduct(abonado, PTVMovilServicioTipoEnum.TARIFA);

            if (!tarifaId.isPresent()) {
                throw new DataErrorException("Falta tarifa");
            }

            Optional<String> bonoVozId = searchProduct(abonado, PTVMovilServicioTipoEnum.BONO_VOZ);
            Optional<String> bonoDatoId = searchProduct(abonado, PTVMovilServicioTipoEnum.BONO_DATOS);

            Map<Long, String> attributesAbonado = abonado.getAttributeMap();

            Optional<ClienteAtributoCCDTO> clienteAtributoMovilCustomerExternalId = cliente
                    .getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (!clienteAtributoMovilCustomerExternalId.isPresent()) {
                throw new DataErrorException("Falta atributo de cliente " + Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);
            }

            LineasSetLineaBody lineasSetLineaBody = new LineasSetLineaBody();

            if (bonoDatoId.isPresent())
                lineasSetLineaBody.setBonoMegas(bonoDatoId.get());
            else
                lineasSetLineaBody.setBonoMegas("0");

            if (bonoVozId.isPresent())
                lineasSetLineaBody.setBonoMinutos(bonoVozId.get());
            else
                lineasSetLineaBody.setBonoMinutos("0");

            lineasSetLineaBody.setContratoProvisional(pTVAuthenticationService.getContratoProvisional());
            lineasSetLineaBody.setCuarto(clienteAtributoMovilCustomerExternalId.get().getValue());
            lineasSetLineaBody.setIccNuevo(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            lineasSetLineaBody.setIccPortabilidad("0");
            lineasSetLineaBody.setNumero("0");
            lineasSetLineaBody.setPortabilidad("S");
            lineasSetLineaBody.setTarifa(tarifaId.get());
            lineasSetLineaBody.setTelefono("0");
            lineasSetLineaBody.setTercero(pTVAuthenticationService.login().getCod());

            LineasSetLineaResponse lineasSetLineaResponse = lineasMovilesApi.setLinea(lineasSetLineaBody, pTVAuthenticationService.getUsr(),
                    pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());

            fileUpload(abonado, lineasSetLineaResponse.getTelf());

            return Optional.of(lineasSetLineaResponse.getPet());
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Optional<String> tarifaId = searchProduct(abonado, PTVMovilServicioTipoEnum.TARIFA);

            if (!tarifaId.isPresent()) {
                throw new DataErrorException("Falta tarifa");
            }

            Optional<String> bonoVozId = searchProduct(abonado, PTVMovilServicioTipoEnum.BONO_VOZ);
            Optional<String> bonoDatoId = searchProduct(abonado, PTVMovilServicioTipoEnum.BONO_DATOS);

            Map<Long, String> attributesAbonado = abonado.getAttributeMap();

            Optional<ClienteAtributoCCDTO> clienteAtributoMovilCustomerExternalId = cliente
                    .getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (!clienteAtributoMovilCustomerExternalId.isPresent()) {
                throw new DataErrorException("Falta atributo de cliente " + Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);
            }

            fileUpload(abonado, abonado.getTxtTerminal());

            LineasGestionPortabilidadesResponse lineasGestionPortabilidadesResponse = findIccidEnGestionPortabilidad(
                    attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));

            if (lineasGestionPortabilidadesResponse == null) {
                LineasSetLineaBody lineasSetLineaBody = new LineasSetLineaBody();

                if (bonoDatoId.isPresent())
                    lineasSetLineaBody.setBonoMegas(bonoDatoId.get());
                else
                    lineasSetLineaBody.setBonoMegas("0");

                if (bonoVozId.isPresent())
                    lineasSetLineaBody.setBonoMinutos(bonoVozId.get());
                else
                    lineasSetLineaBody.setBonoMinutos("0");

                lineasSetLineaBody.setContratoProvisional(pTVAuthenticationService.getContratoProvisional());
                lineasSetLineaBody.setCuarto(clienteAtributoMovilCustomerExternalId.get().getValue());
                lineasSetLineaBody.setIccNuevo(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));

                if (StringUtils.isNotBlank(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE)))
                    lineasSetLineaBody.setIccPortabilidad(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE));
                else
                    lineasSetLineaBody.setIccPortabilidad("0");

                lineasSetLineaBody.setNumero(abonado.getTxtTerminal());
                lineasSetLineaBody.setPortabilidad("C");
                lineasSetLineaBody.setTarifa(tarifaId.get());
                lineasSetLineaBody.setTelefono(abonado.getTxtTerminal());
                lineasSetLineaBody.setTercero(pTVAuthenticationService.login().getCod());

                LineasSetLineaResponse lineasSetLineaResponse = lineasMovilesApi.setLinea(lineasSetLineaBody, pTVAuthenticationService.getUsr(),
                        pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());

                return Optional.of(lineasSetLineaResponse.getPet());
            } else if (!lineasGestionPortabilidadesResponse.getEstado().equalsIgnoreCase(ESTADO_PORTABILIDAD_ACEPTADA)) {
                LineasRetryPortabilidadBody retryPortabilidadBody = new LineasRetryPortabilidadBody();

                retryPortabilidadBody.setCttOficial(pTVAuthenticationService.getContratoOficial());
                retryPortabilidadBody.setnPeticion(lineasGestionPortabilidadesResponse.getPeticion());
                retryPortabilidadBody.setTelefonoPortar(abonado.getTxtTerminal());

                if (StringUtils.isNotBlank(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE)))
                    retryPortabilidadBody.setIccPrepago(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE));
                else
                    retryPortabilidadBody.setIccPrepago("0");

                retryPortabilidadBody.setDocIdentidad(cliente.getTxtIndfiscal());

                LineasRetryPortabilidadResponse retryPortabilidadResponse = lineasMovilesApi.retryPortabilidad(retryPortabilidadBody,
                        pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());

                if (retryPortabilidadResponse == null) {
                    throw new DataErrorException("La peticion retryPortabilidad a PTV no ha devuelto datos");
                } else if (retryPortabilidadResponse.getStatus().equalsIgnoreCase("ERROR")) {
                    throw new DataErrorException("Error PTV: " + retryPortabilidadResponse.getDetalle());
                }

                return Optional.of(lineasGestionPortabilidadesResponse.getPeticion());
            } else {
                throw new DataErrorException("Se ha intentado crear una portabilidad que una línea que se está portando");
            }
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        try {
            filter.setStatus(LineInfo.Status.IN_PROGRESS);

            if (filter.getAction() == Action.NEW_LINE) {
                LineasGetLineasBody lineasGetLineasBody = new LineasGetLineasBody();

                lineasGetLineasBody.setTercero(pTVAuthenticationService.login().getCod());
                lineasGetLineasBody.setContratoProvisional(pTVAuthenticationService.getContratoProvisional());

                List<LineasGetLineasResponse> lineasGetLineasResponseList = lineasMovilesApi.getLineas(lineasGetLineasBody,
                        pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                if (lineasGetLineasResponseList != null) {

                    for (LineasGetLineasResponse lineasGetLineasResponseLoop : lineasGetLineasResponseList) {

                        if (lineasGetLineasResponseLoop.getSim().equalsIgnoreCase(filter.getIccid())) {
                            filter.setPhone(lineasGetLineasResponseLoop.getNumero());
                            filter.setStatus(LineInfo.Status.ACTIVE);

                            break;
                        }
                    }
                }

            } else if (filter.getAction() == Action.PORT_LINE) {
                boolean lineaEncontrada = false;
                LineasGestionPortabilidadesResponse lineasGestionPortabilidadesResponseLoop = findIccidEnGestionPortabilidad(filter.getIccid());

                if (lineasGestionPortabilidadesResponseLoop != null) {

                    if (lineasGestionPortabilidadesResponseLoop.getEstado().equalsIgnoreCase(ESTADO_PORTABILIDAD_RECHAZADA)) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                    } else if (lineasGestionPortabilidadesResponseLoop.getEstado().equalsIgnoreCase(ESTADO_PORTABILIDAD_CANCELADA)) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                    }

                    lineaEncontrada = true;
                }

                if (!lineaEncontrada) {
                    LineasGetLineasBody lineasGetLineasBody = new LineasGetLineasBody();

                    lineasGetLineasBody.setTercero(pTVAuthenticationService.login().getCod());
                    lineasGetLineasBody.setContratoProvisional(pTVAuthenticationService.getContratoProvisional());

                    List<LineasGetLineasResponse> lineasGetLineasResponseList = lineasMovilesApi.getLineas(lineasGetLineasBody,
                            pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                    if (lineasGetLineasResponseList != null) {

                        for (LineasGetLineasResponse lineasGetLineasResponseLoop : lineasGetLineasResponseList) {

                            if (lineasGetLineasResponseLoop.getSim().equalsIgnoreCase(filter.getIccid())
                                    && !lineasGetLineasResponseLoop.getCambio().equals("0")) {
                                SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
                                Calendar ventanaCambio = Calendar.getInstance();
                                ventanaCambio.setTime(sdf.parse(lineasGetLineasResponseLoop.getCambio()));

                                filter.setPortDate(LocalDate.of(ventanaCambio.get(Calendar.YEAR), ventanaCambio.get(Calendar.MONTH) + 1,
                                        ventanaCambio.get(Calendar.DAY_OF_MONTH)));
                                filter.setPhone(lineasGetLineasResponseLoop.getNumero());
                                filter.setStatus(LineInfo.Status.ACTIVE);

                                lineaEncontrada = true;
                                break;
                            }
                        }
                    }

                    if (!lineaEncontrada) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                    }
                }
            } else {
                throw new DataErrorException("Acción no implementada");
            }

            return Optional.of(filter);
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        } catch (ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Linea linea = linea(abonado.getTxtTerminal());

            if (linea == null || StringUtils.isBlank(linea.getTelf()))
                throw new DataErrorException("Línea " + abonado.getTxtTerminal() + " no encontrada en PTV");

            updateTarifa(linea, abonado.getServicios());

            updateBonos(linea, abonado.getServicios());
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
    }

    private boolean servicioActivo(AbonadoServicioCCDTO servicio) {
        Date now = UtilsEnum.instance.limpiarFecha(Calendar.getInstance().getTime());
        Date fecDesde = UtilsEnum.instance.limpiarFecha(servicio.getFecDesde());
        Date fecHasta = servicio.getFecHasta() == null ? null : UtilsEnum.instance.limpiarFecha(servicio.getFecHasta());
        return fecDesde.compareTo(now) <= 0 && (fecHasta == null || fecHasta.compareTo(now) > 0);
    }

    private Optional<ServicioPTVMovilPRDTO> buscarServicioPTVMovilTarifa(List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> listServiciosContratablesPTV = serviciosContratablesPTV.serviciosDisponibles();
        List<ServicioPTVMovilPRDTO> listServiciosPTVMovilActivos = new ArrayList<>();

        for (AbonadoServicioCCDTO servicioContratadoLoop : listServiciosContratados) {

            if (servicioActivo(servicioContratadoLoop) && listServiciosContratablesPTV.containsKey(servicioContratadoLoop.getServicio().getId())) {

                for (ServicioPTVMovilPRDTO servicioPTVMovilLoop : listServiciosContratablesPTV.get(servicioContratadoLoop.getServicio().getId())) {

                    if (servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.TARIFA.ordinal())) {

                        listServiciosPTVMovilActivos.add(servicioPTVMovilLoop);
                    }
                }
            }
        }

        if (listServiciosPTVMovilActivos.isEmpty()) {
            return Optional.empty();
        } else if (listServiciosPTVMovilActivos.size() == 1) {
            return Optional.of(listServiciosPTVMovilActivos.get(0));
        } else {
            throw new DataErrorException("Existe más de un servicio activo del tipo: " + PTVMovilServicioTipoEnum.TARIFA.name());
        }
    }

    private void updateTarifa(Linea linea, List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataErrorException, ApiException, DataRuleException {

        Optional<ServicioPTVMovilPRDTO> servicioContratablePTV = buscarServicioPTVMovilTarifa(listServiciosContratados);

        if (servicioContratablePTV.isPresent()) {
            String idTarifa = servicioContratablePTV.get().getIdPTV().split("@")[0].trim();

            if (!linea.getTarifa().equalsIgnoreCase(idTarifa)) {

                // Establezco la nueva tarifa
                LineasUpdateTarifaBody lineasUpdateTarifaBody = new LineasUpdateTarifaBody();

                lineasUpdateTarifaBody.setCodTercero(pTVAuthenticationService.login().getCod());
                lineasUpdateTarifaBody.setPeticion(linea.getPet());
                lineasUpdateTarifaBody.setTarifa(idTarifa);

                LineasUpdateTarifaResponse lineasUpdateTarifaResponse = lineasMovilesApi.updateTarifa(lineasUpdateTarifaBody,
                        pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                if (!lineasUpdateTarifaResponse.getId().equalsIgnoreCase("OK")) {
                    throw new DataErrorException(lineasUpdateTarifaResponse.getId() + ": " + lineasUpdateTarifaResponse.getDes());
                }

                // Establezco la nueva tarifa se active
                LineasForzarCambioTarifaBody lineasForzarCambioTarifaBody = new LineasForzarCambioTarifaBody();

                lineasForzarCambioTarifaBody.setPeticion(linea.getPet());

                lineasMovilesApi.forzarCambioTarifa(lineasForzarCambioTarifaBody, pTVAuthenticationService.getPwd(),
                        pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());
            }
        }
    }

    private List<ServicioPTVMovilPRDTO> buscarServicioPTVMovilBonos(List<AbonadoServicioCCDTO> listServiciosContratados)
            throws DataRuleException, DataErrorException {

        Map<Long, List<ServicioPTVMovilPRDTO>> listServiciosContratablesPTV = serviciosContratablesPTV.serviciosDisponibles();
        List<ServicioPTVMovilPRDTO> listServiciosPTVMovilActivos = new ArrayList<>();

        for (AbonadoServicioCCDTO servicioContratadoLoop : listServiciosContratados) {

            if (servicioActivo(servicioContratadoLoop) && listServiciosContratablesPTV.containsKey(servicioContratadoLoop.getServicio().getId())) {

                for (ServicioPTVMovilPRDTO servicioPTVMovilLoop : listServiciosContratablesPTV.get(servicioContratadoLoop.getServicio().getId())) {

                    if (servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.BONO_VOZ.ordinal())
                            || servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.BONO_DATOS.ordinal())
                            || servicioPTVMovilLoop.getIndTipo().equals(PTVMovilServicioTipoEnum.BONO_EXTRA.ordinal())) {

                        listServiciosPTVMovilActivos.add(servicioPTVMovilLoop);
                    }
                }
            }
        }

        return listServiciosPTVMovilActivos;
    }

    private void updateBonos(Linea linea, List<AbonadoServicioCCDTO> listServiciosContratados)
            throws ApiException, DataErrorException, DataRuleException {

        // Busco los bonos disponibles para la línea
        LineasBonusForLineBody lineasBonusForLineBody = new LineasBonusForLineBody();

        lineasBonusForLineBody.setPeticion(linea.getPet());

        LineasBonusForLineResponse lineasBonusForLineResponse = lineasMovilesApi.bonusForLine(lineasBonusForLineBody,
                pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

        // Si la línea no tiene bonos disponibles no hacemos nada
        if (lineasBonusForLineResponse != null //
                && lineasBonusForLineResponse.getObjetoModelo() != null //
                && !lineasBonusForLineResponse.getObjetoModelo().isEmpty()) {

            List<ServicioPTVMovilPRDTO> listServicioPTVMovilBonos = buscarServicioPTVMovilBonos(listServiciosContratados);

            for (ServicioPTVMovilPRDTO servicioPTVMovil : listServicioPTVMovilBonos) {
                boolean activarBono = false;
                String idBono = servicioPTVMovil.getIdPTV().split("@")[0].trim();

                // Tengo que verificar si el bono a instalar está disponible para la línea
                for (ObjetoModelo lineasBonusForLineResponseObjetoModeloLoop : lineasBonusForLineResponse.getObjetoModelo()) {

                    if (lineasBonusForLineResponseObjetoModeloLoop.getDescripcion().equalsIgnoreCase(idBono)) {
                        activarBono = true;
                        break;
                    }
                }

                if (activarBono) {
                    // Buscamos los bonos asigandos a la línea
                    LineasGetBonosBody lineasGetBonosBody = new LineasGetBonosBody();

                    lineasGetBonosBody.setPeticion(linea.getPet());

                    List<LineasGetBonusResponse> listLineasGetBonosResponse = lineasMovilesApi.getBonos(lineasGetBonosBody,
                            pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken());

                    // Sí la línea tiene algun bono asignado verifico ai el bono a asignar ya está asigando
                    if (listLineasGetBonosResponse != null) {
                        for (LineasGetBonusResponse lineasGetBonusResponseLoop : listLineasGetBonosResponse) {

                            if (lineasGetBonusResponseLoop.getRegistro().getObjeto().equalsIgnoreCase(idBono)) {
                                activarBono = false;
                                break;
                            }
                        }
                    }

                    if (activarBono) {
                        // Activamos los bonos
                        LineasActivateBonusBody lineasActivateBonusBody = new LineasActivateBonusBody();

                        lineasActivateBonusBody.setCodTercero(pTVAuthenticationService.login().getCod());
                        lineasActivateBonusBody.setPeticion(linea.getPet());
                        lineasActivateBonusBody.setBono(idBono);

                        LineasActivateBonusResponse lineasActivateBonusResponse = lineasMovilesApi.activateBonus(lineasActivateBonusBody,
                                pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());

                        if (!lineasActivateBonusResponse.getId().equalsIgnoreCase("OK")) {
                            throw new DataErrorException(lineasActivateBonusResponse.getId() + ": " + lineasActivateBonusResponse.getDes());
                        }
                    }
                }
            }
        }
    }

    private boolean esOtroTitular(AbonadosCCDTO abonado) {
        String otroTitular = abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR);
        return !StringUtils.isBlank(otroTitular) && UtilsEnum.instance.esConfirmacionPositiva(otroTitular);
    }

    @Override
    public void changeCustomer(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            if (esOtroTitular(abonado)) {
                Optional<ClienteAtributoCCDTO> customerExternalId = cliente
                        .getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);

                if (!customerExternalId.isPresent() || StringUtils.isBlank(customerExternalId.get().getValue()))
                    throw new DataErrorException("No existe el atributo " + Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID
                            + " en el cliente " + cliente.getId());

                Linea linea = linea(abonado.getTxtTerminal());

                if (linea == null || StringUtils.isBlank(linea.getTelf()))
                    throw new DataErrorException("Línea " + abonado.getTxtTerminal() + " no encontrada en PTV");

                if (!linea.getCuarto().equals(customerExternalId.get().getValue())) {
                    LineasCambioTitularBody lineasCambioTitularBody = new LineasCambioTitularBody();

                    lineasCambioTitularBody.setCuarto(customerExternalId.get().getValue());
                    lineasCambioTitularBody.setTelefono(abonado.getTxtTerminal());
                    lineasCambioTitularBody.setTercero(pTVAuthenticationService.login().getCod());

                    LineasCambioTitularResponse lineasCambioTitularResponse = lineasMovilesApi.cambioTitular(lineasCambioTitularBody,
                            pTVAuthenticationService.getUsr(), pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());

                    if (lineasCambioTitularResponse.getEst().equalsIgnoreCase("ERROR")) {
                        throw new DataErrorException("PTV: " + lineasCambioTitularResponse.getDetalle());
                    }
                }
            }
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    private Linea linea(String msisdn) throws DataErrorException, ApiException {
        LineasAdvancedFindBody lineasAdvancedFindBody = new LineasAdvancedFindBody();

        lineasAdvancedFindBody.setTercero(pTVAuthenticationService.login().getCod());
        lineasAdvancedFindBody.setTelefono(msisdn);

        return lineasMovilesApi.advancedFind(lineasAdvancedFindBody, pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(),
                pTVAuthenticationService.getToken());
    }

    private boolean fileExistsInPTV(String filename, String telefono) throws DataErrorException, ApiException {
        ContratosGetDocumentationNamesBody contratosGetDocumentationNamesBody = new ContratosGetDocumentationNamesBody();

        contratosGetDocumentationNamesBody.setTercero(pTVAuthenticationService.login().getCod());
        contratosGetDocumentationNamesBody.setTelefono(telefono);

        List<String> listDocumentos = contratosApi.getDocumentationNames(contratosGetDocumentationNamesBody, pTVAuthenticationService.getUsr(),
                pTVAuthenticationService.getToken());

        if (listDocumentos != null) {
            for (String documentoLoop : listDocumentos) {
                if (documentoLoop.equals(filename)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void fileUpload(AbonadosCCDTO abonado, String telefono) throws DataRuleException, DataErrorException, ApiException {
        GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
        gestionDocumental.setTipo("PTV");
        gestionDocumental.setCodAbonado(abonado.getId());

        List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

        if (listGestionDocumental != null) {

            for (GestionDocumentalCCDTO iGestionDocumental : listGestionDocumental) {

                StreamDTO stream = gestionDocumentalCCService.file(iGestionDocumental);

                if (!fileExistsInPTV(stream.getName(), telefono)) {
                    ContratosUploadDocumentationBody contratosUploadDocumentationBody = new ContratosUploadDocumentationBody();

                    contratosUploadDocumentationBody.setNombreDoc(stream.getName());
                    contratosUploadDocumentationBody.setTelefono(telefono);
                    contratosUploadDocumentationBody.setTercero(pTVAuthenticationService.login().getCod());
                    contratosUploadDocumentationBody.setBase64Doc(new String(Base64.getEncoder().encode(stream.getStream())));

                    Optional<String> extension = UtilsEnum.instance.getExtensionByStringHandling(stream.getName());
                    if (extension.isPresent()) {
                        contratosUploadDocumentationBody.setExtensionDocumento(MimeTypes.getMimeType(extension.get().toLowerCase()));
                    } else {
                        contratosUploadDocumentationBody.setExtensionDocumento("");
                    }

                    contratosApi.uploadDocumentation(contratosUploadDocumentationBody, pTVAuthenticationService.getUsr(),
                            pTVAuthenticationService.getToken());
                }
            }
        }
    }

    private Optional<String> searchProduct(AbonadosCCDTO abonado, PTVMovilServicioTipoEnum pTVServicioTipo) throws DataErrorException {
        Map<Long, List<ServicioPTVMovilPRDTO>> serviciosDisponibles = null;

        try {
            serviciosDisponibles = serviciosContratablesPTV.serviciosDisponibles();
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {

            if (serviciosDisponibles.containsKey(servicioContratado.getServicio().getId())) {

                for (ServicioPTVMovilPRDTO servicioPTVMovil : serviciosDisponibles.get(servicioContratado.getServicio().getId())) {

                    if (servicioPTVMovil.getIndTipo() == pTVServicioTipo.ordinal()) {
                        return Optional.of(servicioPTVMovil.getIdPTV().split("@")[0].trim());
                    }
                }
            }
        }

        return Optional.empty();
    }

    private LineasGestionPortabilidadesResponse findIccidEnGestionPortabilidad(String iccid) throws ApiException, DataErrorException {
        LineasGestionPortabilidadesBody lineasGestionPortabilidadesBody = new LineasGestionPortabilidadesBody();

        lineasGestionPortabilidadesBody.setDni(pTVAuthenticationService.getUsr());
        lineasGestionPortabilidadesBody.setTercero(pTVAuthenticationService.login().getCod());
        lineasGestionPortabilidadesBody.setCprovisional(pTVAuthenticationService.getContratoProvisional());
        lineasGestionPortabilidadesBody.setContrato(pTVAuthenticationService.getContratoOficial());

        List<LineasGestionPortabilidadesResponse> lineasGestionPortabilidadesResponseList = lineasMovilesApi.gestionPortabilidades(
                lineasGestionPortabilidadesBody, pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(),
                pTVAuthenticationService.getToken());

        if (lineasGestionPortabilidadesResponseList != null) {

            for (LineasGestionPortabilidadesResponse lineasGestionPortabilidadesResponseLoop : lineasGestionPortabilidadesResponseList) {

                if (lineasGestionPortabilidadesResponseLoop.getSim().equalsIgnoreCase(iccid)) {
                    return lineasGestionPortabilidadesResponseLoop;
                }
            }
        }

        return null;
    }

    private LineasGestionPortabilidadesResponse findMsisdnEnGestionPortabilidad(String msisdn) throws ApiException, DataErrorException {
        LineasGestionPortabilidadesBody lineasGestionPortabilidadesBody = new LineasGestionPortabilidadesBody();

        lineasGestionPortabilidadesBody.setDni(pTVAuthenticationService.getUsr());
        lineasGestionPortabilidadesBody.setTercero(pTVAuthenticationService.login().getCod());
        lineasGestionPortabilidadesBody.setCprovisional(pTVAuthenticationService.getContratoProvisional());
        lineasGestionPortabilidadesBody.setContrato(pTVAuthenticationService.getContratoOficial());

        List<LineasGestionPortabilidadesResponse> lineasGestionPortabilidadesResponseList = lineasMovilesApi.gestionPortabilidades(
                lineasGestionPortabilidadesBody, pTVAuthenticationService.getPwd(), pTVAuthenticationService.getUsr(),
                pTVAuthenticationService.getToken());

        if (lineasGestionPortabilidadesResponseList != null) {

            for (LineasGestionPortabilidadesResponse lineasGestionPortabilidadesResponseLoop : lineasGestionPortabilidadesResponseList) {

                if (lineasGestionPortabilidadesResponseLoop.getNumero().equalsIgnoreCase(msisdn)) {
                    return lineasGestionPortabilidadesResponseLoop;
                }
            }
        }

        return null;
    }

    @Override
    public void setRiskLimit(AbonadosCCDTO abonado) throws DataErrorException {
        try {
            LineasGetGuardarLimiteRiesgoBody lineasGetGuardarLimiteRiesgoBody = new LineasGetGuardarLimiteRiesgoBody();
            lineasGetGuardarLimiteRiesgoBody.setTelefono(abonado.getTxtTerminal());
            lineasGetGuardarLimiteRiesgoBody.setTerceroCliente(pTVAuthenticationService.login().getCod());

            Optional<ParamGSDTO> param = gsParamService.find(FinalParamGSEnum.MQ_PTV_MOVIL_LIMITE_RIESTO_IMPORTE);
            if (!param.isPresent())
                return;

            lineasGetGuardarLimiteRiesgoBody.setLimite(param.get().getValor());

            param = gsParamService.find(FinalParamGSEnum.MQ_PTV_MOVIL_LIMITE_RIESTO_BLOQUEO);
            if (!param.isPresent())
                return;

            lineasGetGuardarLimiteRiesgoBody.setBloqueo(param.get().getValor());

            lineasMovilesApi.getGuardarLimiteRiesgo(lineasGetGuardarLimiteRiesgoBody, pTVAuthenticationService.getUsr(),
                    pTVAuthenticationService.getToken(), pTVAuthenticationService.getPwd());
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }
}
