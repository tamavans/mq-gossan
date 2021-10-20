package es.gossan.mq.it.thirdparties.ptv.fijo.connector;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.pr.ServicioPTVFijoPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.MimeTypes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.telecom.ptv.fijo.client.ApiException;
import es.gossan.it.telecom.ptv.fijo.client.api.ContratosApi;
import es.gossan.it.telecom.ptv.fijo.client.api.DocumentacionApi;
import es.gossan.it.telecom.ptv.fijo.client.api.LineasApi;
import es.gossan.it.telecom.ptv.fijo.client.model.InfoLinea;
import es.gossan.it.telecom.ptv.fijo.client.model.RegistroContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestGetContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestGetLineas;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestPostDocumento;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestSetLineaFija;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestSetUsuario;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseGetContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponsePostDocumento;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseSetLineaFija;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseSetUsuario;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.ptv.fijo.actions.ServiciosContratablesPTVFijo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class PTVFijoConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private ServiciosContratablesPTVFijo serviciosContratables;
    private PTVFijoAuthenticationService authenticationService;
    private GestionDocumentalCCService gestionDocumentalCCService;
    private LineasApi lineasApi;
    private ContratosApi contratosApi;
    private DocumentacionApi documentacionApi;

    public PTVFijoConnectorImpl(//
            String url, //
            ServiciosContratablesPTVFijo serviciosContratables, //
            PTVFijoAuthenticationService authenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this(url, serviciosContratables, authenticationService, gestionDocumentalCCService, null, null, null);
    }

    public PTVFijoConnectorImpl(//
            String url, //
            ServiciosContratablesPTVFijo serviciosContratables, //
            PTVFijoAuthenticationService authenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService, //
            ContratosApi contratosApi, //
            LineasApi lineasApi, //
            DocumentacionApi documentacionApi) {

        this.serviciosContratables = serviciosContratables;
        this.authenticationService = authenticationService;
        this.gestionDocumentalCCService = gestionDocumentalCCService;

        if (contratosApi != null) {
            this.contratosApi = contratosApi;
        } else {
            this.contratosApi = new ContratosApi();
            this.contratosApi.getApiClient().setBasePath(url).setDebugging(true);
        }

        if (lineasApi != null) {
            this.lineasApi = lineasApi;
        } else {
            this.lineasApi = new LineasApi();
            this.lineasApi.getApiClient().setBasePath(url).setDebugging(true);
        }

        if (documentacionApi != null) {
            this.documentacionApi = documentacionApi;
        } else {
            this.documentacionApi = new DocumentacionApi();
            this.documentacionApi.getApiClient().setBasePath(url).setDebugging(true);
        }
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID);

        if (attribute.isPresent()) {
            return Optional.of(attribute.get().getValue());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> externalID = customer.getAttribute(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID);

        return (externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue()));
    }

    @Override
    public String createCustomer(ClienteCCDTO customer) throws DataErrorException {
        try {
            RequestSetUsuario requestSetUsuario = GetAccountRequest.from.customer(customer);
            requestSetUsuario.setIdcliente(authenticationService.getIdCliente());

            ResponseSetUsuario responseSetUsuario = contratosApi.setUsuario(requestSetUsuario, authenticationService.getAuth());
            String usuarioId;

            if (StringUtils.isNotBlank(responseSetUsuario.getError())) {
                if (responseSetUsuario.getError().contains("Ya existe codigo para este cliente: ")) {
                    usuarioId = responseSetUsuario.getError().replace("Ya existe codigo para este cliente: ", "").trim();
                } else {
                    throw new DataErrorException(responseSetUsuario.getError());
                }
            } else {
                usuarioId = responseSetUsuario.getCodTercero();
            }

            customerExternalIdPersistir(customer, usuarioId);

            return usuarioId;
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            RequestGetContrato requestGetContrato = new RequestGetContrato();

            requestGetContrato.setUsername(authenticationService.getAuth().getUser());
            requestGetContrato.setPassword(authenticationService.getAuth().getPass());

            ResponseGetContrato responseGetContrato = contratosApi.getContratos(requestGetContrato, authenticationService.getAuth());

            for (RegistroContrato iRegistro : responseGetContrato.getRegistro()) {

                RequestGetLineas requestGetLineas = new RequestGetLineas();

                requestGetLineas.setContrato(iRegistro.getContrato());
                requestGetLineas.setTercero(iRegistro.getTercero());

                List<InfoLinea> listInfoLinea = lineasApi.getLineas(requestGetLineas, authenticationService.getAuth());

                for (InfoLinea iInfoLinea : listInfoLinea) {
                    if (iInfoLinea.getTlfno().equals(msisdn)) {
                        return true;
                    }
                }
            }

            return false;
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioPTVFijoPRDTO>> serviciosDisponibles = null;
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
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Map<Long, String> attributesAbonado = abonado.getAttributeMap();

            fileUpload(abonado);

            RequestSetLineaFija requestSetLineaFija = new RequestSetLineaFija();

            requestSetLineaFija.setBono("0");
            requestSetLineaFija.setContratoOficial(attributesAbonado.get(Constantes.Atributos.Telefonia.Ptv.FIJO_CONTRATO_OFICIAL));
            requestSetLineaFija.setCuarto(cliente.getAttribute(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID).get().getValue());
            requestSetLineaFija.setNumero("0");
            requestSetLineaFija.setPortabilidad("N");
            requestSetLineaFija.setTarifa("0");
            requestSetLineaFija.setTecnologia("TRUNK");

            ResponseSetLineaFija responseSetLineaFija = lineasApi.setLineaFija(requestSetLineaFija, authenticationService.getAuth());

            if (StringUtils.isNotBlank(responseSetLineaFija.getRegistro().getError())) {
                throw new DataErrorException("Error: " + responseSetLineaFija.getRegistro().getError());
            }

            return Optional.of(responseSetLineaFija.getRegistro().getNumero());
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        } catch (ApiException e) {
            throw new DataErrorException("Msg: " + e.getMessage() + " - Response: " + e.getResponseBody(), e);
        }
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            fileUpload(abonado);

            RequestSetLineaFija requestSetLineaFija = new RequestSetLineaFija();

            requestSetLineaFija.setBono("0");
            requestSetLineaFija.setContratoOficial(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.Ptv.FIJO_CONTRATO_OFICIAL));
            requestSetLineaFija.setCuarto(cliente.getAttribute(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID).get().getValue());
            requestSetLineaFija.setNumero(abonado.getTxtTerminal());
            requestSetLineaFija.setPortabilidad("S");
            requestSetLineaFija.setTarifa("0");
            requestSetLineaFija.setTecnologia("TRUNK");

            ResponseSetLineaFija responseSetLineaFija = lineasApi.setLineaFija(requestSetLineaFija, authenticationService.getAuth());

            if (StringUtils.isNotBlank(responseSetLineaFija.getRegistro().getError())) {
                throw new DataErrorException("Error: " + responseSetLineaFija.getRegistro().getError());
            }

            return Optional.of(responseSetLineaFija.getRegistro().getNumero());
        } catch (DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        try {
            filter.setStatus(LineInfo.Status.IN_PROGRESS);

            RequestGetContrato requestGetContrato = new RequestGetContrato();

            requestGetContrato.setUsername(authenticationService.getAuth().getUser());
            requestGetContrato.setPassword(authenticationService.getAuth().getPass());

            ResponseGetContrato responseGetContrato = contratosApi.getContratos(requestGetContrato, authenticationService.getAuth());

            for (RegistroContrato iRegistro : responseGetContrato.getRegistro()) {

                RequestGetLineas requestGetLineas = new RequestGetLineas();

                requestGetLineas.setContrato(iRegistro.getContrato());
                requestGetLineas.setTercero(iRegistro.getTercero());

                List<InfoLinea> listGetLineasResponse = lineasApi.getLineas(requestGetLineas, authenticationService.getAuth());

                for (InfoLinea iGetLineasResponse : listGetLineasResponse) {

                    if (iGetLineasResponse.getTlfno().equalsIgnoreCase(filter.getId())) {

                        if (!iGetLineasResponse.getHora().equals("0") && !iGetLineasResponse.getVentana().equals("0")) {

                            SimpleDateFormat sdf = new SimpleDateFormat("yyMMdd");
                            Calendar ventana = Calendar.getInstance();
                            ventana.setTime(sdf.parse(StringUtils.right(iGetLineasResponse.getVentana(), 6)));
                            filter.setPortDate(
                                    LocalDate.of(ventana.get(Calendar.YEAR), ventana.get(Calendar.MONTH) + 1, ventana.get(Calendar.DAY_OF_MONTH)));

                            filter.setPhone(iGetLineasResponse.getTlfno());

                            if (iGetLineasResponse.getEstadoLinea().toLowerCase().contains("rechazada")) {
                                filter.setStatus(LineInfo.Status.REJECTED);
                            } else if (iGetLineasResponse.getEstadoLinea().toLowerCase().contains("confirmada")) {
                                filter.setStatus(LineInfo.Status.ACTIVE);
                            }
                        }

                        break;
                    }
                }
            }

            return Optional.of(filter);

        } catch (ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        } catch (ApiException e) {
            throw new DataErrorException(e.getResponseBody(), e);
        }
    }

    private void fileUpload(AbonadosCCDTO abonado) throws DataErrorException, DataRuleException, ApiException {
        GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
        gestionDocumental.setTipo("PTV");
        gestionDocumental.setCodAbonado(abonado.getId());

        List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

        if (listGestionDocumental != null) {

            for (GestionDocumentalCCDTO iGestionDocumental : listGestionDocumental) {

                StreamDTO stream = gestionDocumentalCCService.file(iGestionDocumental);

                RequestPostDocumento requestPostDocumento = new RequestPostDocumento();

                requestPostDocumento.setCodigoCuarto(""); // Opcional
                requestPostDocumento.setCodigoTercero(authenticationService.getIdCliente());
                requestPostDocumento.setContenido(new String(Base64.getEncoder().encode(stream.getStream())));
                requestPostDocumento.setDniCliente(abonado.getCliente().getTxtIndfiscal());
                requestPostDocumento.setIncidencia(""); // Opcional
                requestPostDocumento.setNombre(stream.getName());
                requestPostDocumento.setSim(""); // Opcional

                Optional<String> extension = UtilsEnum.instance.getExtensionByStringHandling(stream.getName());
                if (extension.isPresent()) {
                    requestPostDocumento.setTipomime(MimeTypes.getMimeType(extension.get().toLowerCase()));
                } else {
                    requestPostDocumento.setTipomime("");
                }

                ResponsePostDocumento responsePostDocumento = documentacionApi.postDocumento(requestPostDocumento, authenticationService.getAuth());

                if (!responsePostDocumento.getStatus().equals("OK")) {
                    throw new DataErrorException(responsePostDocumento.getMensaje());
                }
            }
        }
    }

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("No implementado");
    }

    @Override
    public void changeHolder(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        // No hacemos nada
    }

    private void customerExternalIdPersistir(ClienteCCDTO customer, String movilCustomerExternalId) throws DataErrorException {
        try {
            if (customer.getId() != null) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(customer);
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}