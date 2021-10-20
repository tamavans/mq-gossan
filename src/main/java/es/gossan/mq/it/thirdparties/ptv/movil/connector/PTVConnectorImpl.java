package es.gossan.mq.it.thirdparties.ptv.movil.connector;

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
import es.gossan.common.dto.app.pr.PTVMovilServicioTipoEnum;
import es.gossan.common.dto.app.pr.ServicioPTVMovilPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.MimeTypes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.telecom.ptv.PTVException;
import es.gossan.it.telecom.ptv.PTVService;
import es.gossan.it.telecom.ptv.PTVServiceImpl;
import es.gossan.it.telecom.ptv.model.GetDocumentosSimRequest;
import es.gossan.it.telecom.ptv.model.GetDocumentosSimResponse;
import es.gossan.it.telecom.ptv.model.GetLineasRequest;
import es.gossan.it.telecom.ptv.model.GetLineasResponse;
import es.gossan.it.telecom.ptv.model.GetUsuarioRequest;
import es.gossan.it.telecom.ptv.model.GetUsuarioResponse;
import es.gossan.it.telecom.ptv.model.SetDocRequest;
import es.gossan.it.telecom.ptv.model.SetLineaRequest;
import es.gossan.it.telecom.ptv.model.SetLineaResponse;
import es.gossan.it.telecom.ptv.model.SetUsuarioRequest;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.ptv.movil.actions.ServiciosContratablesPTV;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class PTVConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private ServiciosContratablesPTV serviciosContratablesPTV;
    private PTVAuthenticationService pTVAuthenticationService;
    private PTVService pTVService;
    private GestionDocumentalCCService gestionDocumentalCCService;

    public PTVConnectorImpl(//
            String url, //
            String username, //
            String password, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this(url, username, password, serviciosContratablesPTV, pTVAuthenticationService, gestionDocumentalCCService, null);
    }

    public PTVConnectorImpl(//
            String url, //
            String username, //
            String password, //
            ServiciosContratablesPTV serviciosContratablesPTV, //
            PTVAuthenticationService pTVAuthenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService, //
            PTVService pTVService) {

        this.serviciosContratablesPTV = serviciosContratablesPTV;
        this.pTVAuthenticationService = pTVAuthenticationService;
        this.gestionDocumentalCCService = gestionDocumentalCCService;

        if (pTVService != null) {
            this.pTVService = pTVService;
        } else {
            this.pTVService = new PTVServiceImpl(url, username, password);
        }
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        try {
            Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (attribute.isPresent()) {
                return Optional.of(attribute.get().getValue());
            } else {
                GetUsuarioRequest getUsuarioRequest = new GetUsuarioRequest();

                getUsuarioRequest.setIdcliente(customer.getTxtIndfiscal());
                getUsuarioRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
                getUsuarioRequest.setToken(pTVAuthenticationService.getAuth().getToken());

                Optional<GetUsuarioResponse> optionalGetUsuarioResponse = pTVService.getUsuario(getUsuarioRequest);

                if (optionalGetUsuarioResponse.isPresent()) {
                    customerExternalIdPersistir(customer, optionalGetUsuarioResponse.get().getCodigo());
                    return Optional.of(optionalGetUsuarioResponse.get().getCodigo());
                } else {
                    return Optional.empty();
                }
            }
        } catch (PTVException e) {
            throw new DataErrorException(e.getMessage(), e);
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
            SetUsuarioRequest setUsuarioRequest = GetAccountRequest.from.customer(customer);

            setUsuarioRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
            setUsuarioRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
            setUsuarioRequest.setToken(pTVAuthenticationService.getAuth().getToken());
            setUsuarioRequest.setClave(pTVAuthenticationService.getAuth().getPasswd());

            String customerId = pTVService.setUsuario(setUsuarioRequest);
            if (StringUtils.isNotBlank(customerId)) {
                customerExternalIdPersistir(customer, customerId);
                return customerId;
            } else {
                throw new DataErrorException("No se ha podido obtener el customerId");
            }
        } catch (PTVException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            GetLineasRequest getLineasRequest = new GetLineasRequest();

            getLineasRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
            getLineasRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
            getLineasRequest.setToken(pTVAuthenticationService.getAuth().getToken());

            Optional<List<GetLineasResponse>> listGetLineasResponse = pTVService.getLineas(getLineasRequest);

            if (listGetLineasResponse.isPresent()) {

                for (GetLineasResponse iGetLineasResponse : listGetLineasResponse.get()) {
                    if (iGetLineasResponse.getTelefono().equalsIgnoreCase(msisdn)) {
                        return true;
                    }
                }
            }

            return false;
        } catch (PTVException e) {
            throw new DataErrorException(e.getMessage(), e);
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

            fileUpload(abonado, attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID),
                    clienteAtributoMovilCustomerExternalId.get().getValue());

            SetLineaRequest setLineaRequest = new SetLineaRequest();

            setLineaRequest.setContrato(pTVAuthenticationService.login().getContract());
            setLineaRequest.setTarifa(tarifaId.get());

            if (bonoVozId.isPresent())
                setLineaRequest.setBonos(bonoVozId.get());
            else
                setLineaRequest.setBonos("");

            if (bonoDatoId.isPresent())
                setLineaRequest.setDatos(bonoDatoId.get());
            else
                setLineaRequest.setDatos("");

            setLineaRequest.setPortabilidad("S");
            setLineaRequest.setSim(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            setLineaRequest.setIdsubcliente(clienteAtributoMovilCustomerExternalId.get().getValue());

            setLineaRequest.setAntiguasim("");
            setLineaRequest.setTelefono("");

            setLineaRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
            setLineaRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
            setLineaRequest.setToken(pTVAuthenticationService.getAuth().getToken());

            SetLineaResponse setLineaResponse = pTVService.setLinea(setLineaRequest);

            return Optional.of(setLineaResponse.getIncidencia());
        } catch (PTVException | DataRuleException e) {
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

            fileUpload(abonado, attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID),
                    clienteAtributoMovilCustomerExternalId.get().getValue());

            SetLineaRequest setLineaRequest = new SetLineaRequest();

            setLineaRequest.setContrato(pTVAuthenticationService.login().getContract());
            setLineaRequest.setTarifa(tarifaId.get());

            if (bonoVozId.isPresent())
                setLineaRequest.setBonos(bonoVozId.get());
            else
                setLineaRequest.setBonos("");

            if (bonoDatoId.isPresent())
                setLineaRequest.setDatos(bonoDatoId.get());
            else
                setLineaRequest.setDatos("");

            setLineaRequest.setPortabilidad("C");
            setLineaRequest.setSim(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            setLineaRequest.setIdsubcliente(clienteAtributoMovilCustomerExternalId.get().getValue());

            if (StringUtils.isNotBlank(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE)))
                setLineaRequest.setAntiguasim(attributesAbonado.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE));
            else
                setLineaRequest.setAntiguasim("");

            setLineaRequest.setTelefono(abonado.getTxtTerminal());

            setLineaRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
            setLineaRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
            setLineaRequest.setToken(pTVAuthenticationService.getAuth().getToken());

            SetLineaResponse setLineaResponse = pTVService.setLinea(setLineaRequest);

            return Optional.of(setLineaResponse.getIncidencia());
        } catch (PTVException | DataRuleException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        try {
            filter.setStatus(LineInfo.Status.IN_PROGRESS);

            GetLineasRequest getLineasRequest = new GetLineasRequest();

            getLineasRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
            getLineasRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
            getLineasRequest.setToken(pTVAuthenticationService.getAuth().getToken());

            Optional<List<GetLineasResponse>> listGetLineasResponse = pTVService.getLineas(getLineasRequest);

            if (listGetLineasResponse.isPresent()) {

                for (GetLineasResponse iGetLineasResponse : listGetLineasResponse.get()) {

                    if (iGetLineasResponse.getSim().equalsIgnoreCase(filter.getIccid())) {

                        if (iGetLineasResponse.getEstadoLinea().equalsIgnoreCase("confirmada")) {

                            if (StringUtils.isNoneBlank(iGetLineasResponse.getVentana()) && iGetLineasResponse.getVentana().length() == 7) {
                                SimpleDateFormat sdf = new SimpleDateFormat("yyMMdd");
                                Calendar ventana = Calendar.getInstance();
                                ventana.setTime(sdf.parse(StringUtils.right(iGetLineasResponse.getVentana(), 6)));
                                filter.setPortDate(LocalDate.of(ventana.get(Calendar.YEAR), ventana.get(Calendar.MONTH) + 1,
                                        ventana.get(Calendar.DAY_OF_MONTH)));
                            }

                            filter.setPhone(iGetLineasResponse.getTelefono());
                            filter.setStatus(LineInfo.Status.ACTIVE);
                        } else if (iGetLineasResponse.getEstado().toLowerCase().contains("rechazada")) {
                            filter.setStatus(LineInfo.Status.REJECTED);
                        }

                        break;
                    }
                }
            }

            return Optional.of(filter);

        } catch (PTVException | ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    private boolean fileExistsInPTV(String filename, String iccid) throws PTVException {
        GetDocumentosSimRequest getDocumentosSimRequest = new GetDocumentosSimRequest();

        getDocumentosSimRequest.setSim(iccid);
        getDocumentosSimRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
        getDocumentosSimRequest.setToken(pTVAuthenticationService.getAuth().getToken());

        Optional<List<GetDocumentosSimResponse>> listGetDocumentosSinResponse = pTVService.getDocumentosSim(getDocumentosSimRequest);

        if (listGetDocumentosSinResponse.isPresent()) {
            for (GetDocumentosSimResponse iGetDocumentosSimResponse : listGetDocumentosSinResponse.get()) {
                if (iGetDocumentosSimResponse.getNombre().equals(filename)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void fileUpload(AbonadosCCDTO abonado, String iccid, String idclientePTV) throws DataErrorException, DataRuleException, PTVException {
        GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
        gestionDocumental.setTipo("PTV");
        gestionDocumental.setCodAbonado(abonado.getId());

        List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

        if (listGestionDocumental != null) {

            for (GestionDocumentalCCDTO iGestionDocumental : listGestionDocumental) {

                StreamDTO stream = gestionDocumentalCCService.file(iGestionDocumental);

                if (!fileExistsInPTV(stream.getName(), iccid)) {
                    SetDocRequest setDocRequest = new SetDocRequest();

                    setDocRequest.setNombre(stream.getName());
                    setDocRequest.setNif(abonado.getCliente().getTxtIndfiscal());
                    setDocRequest.setDatos(new String(Base64.getEncoder().encode(stream.getStream())));

                    Optional<String> extension = UtilsEnum.instance.getExtensionByStringHandling(stream.getName());
                    if (extension.isPresent()) {
                        setDocRequest.setTipoMime(MimeTypes.getMimeType(extension.get().toLowerCase()));
                    } else {
                        setDocRequest.setTipoMime("");
                    }

                    setDocRequest.setSim(iccid);
                    setDocRequest.setIdsubcliente(idclientePTV);
                    setDocRequest.setIncidencia("");

                    setDocRequest.setIdcliente(pTVAuthenticationService.login().getCustomerId());
                    setDocRequest.setUsuario(pTVAuthenticationService.getAuth().getUser());
                    setDocRequest.setToken(pTVAuthenticationService.getAuth().getToken());

                    pTVService.setDoc(setDocRequest);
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

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("No implementado");
    }

    @Override
    public void changeHolder(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("No implementado");
    }

    private void customerExternalIdPersistir(ClienteCCDTO customer, String movilCustomerExternalId) throws DataErrorException {
        try {
            if (customer.getId() != null) {
                ClienteAtributoCCDTO attrCustomerExternalId = new ClienteAtributoCCDTO(customer);
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.MOVIL_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}
