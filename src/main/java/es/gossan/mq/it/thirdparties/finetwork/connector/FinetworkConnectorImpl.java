package es.gossan.mq.it.thirdparties.finetwork.connector;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.pr.ServicioFinetworkPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.finetwork.client.ApiClient;
import es.gossan.it.finetwork.client.ApiException;
import es.gossan.it.finetwork.client.api.CustomerApi;
import es.gossan.it.finetwork.client.api.PhonelinesApi;
import es.gossan.it.finetwork.client.api.ServicesApi;
import es.gossan.it.finetwork.client.model.CustomersCreateResponse;
import es.gossan.it.finetwork.client.model.Phoneline;
import es.gossan.it.finetwork.client.model.ServicesFileUploadResponse;
import es.gossan.it.finetwork.client.model.ServicesNewlineRequest;
import es.gossan.it.finetwork.client.model.ServicesPortabilityRequest;
import es.gossan.it.finetwork.client.model.ServicesPortabilityResponse;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.finetwork.actions.ServiciosContratablesFinetwork;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class FinetworkConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private GestionDocumentalCCService gestionDocumentalCCService;
    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private ServiciosContratablesFinetwork serviciosContratablesFinetwork;
    private AuthenticationService authenticationService;
    private CustomerApi customerApi;
    private PhonelinesApi phonelinesApi;
    private ServicesApi servicesApi;
    private boolean debug = true;
    private int shopId;

    // Los estados los pongo como cadena ya que es lo que me han pasado
    private static final String PHONELINE_STATUS_ACTIVADO = "ACTIVADO";
    private static final String PHONELINE_STATUS_CANCELADO = "CANCELADO";
    private static final String PHONELINE_STATUS_BAJA = "BAJA";
    private static final String PHONELINE_STATUS_PORTABILIDAD_CANCELADA = "PORTABILIDAD CANCELADA";
    private static final String PHONELINE_STATUS_PORTABILIDAD_RECHAZADA = "PORTABILIDAD RECHAZADA";
    private static final String PHONELINE_STATUS_PORTABILIDAD_ERROR = "PORTABILIDAD ERROR";

    public FinetworkConnectorImpl(int shopId, //
            String url, //
            ServiciosContratablesFinetwork serviciosContratablesFinetwork, //
            AuthenticationService authenticationService, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this(shopId, url, serviciosContratablesFinetwork, authenticationService, null, null, null, gestionDocumentalCCService);
    }

    public FinetworkConnectorImpl(int shopId, //
            String url, //
            ServiciosContratablesFinetwork serviciosContratablesFinetwork, //
            AuthenticationService authenticationService, //
            CustomerApi customerApi, //
            PhonelinesApi phonelinesApi, //
            ServicesApi servicesApi, //
            GestionDocumentalCCService gestionDocumentalCCService) {

        this.serviciosContratablesFinetwork = serviciosContratablesFinetwork;
        this.authenticationService = authenticationService;
        this.shopId = shopId;
        this.gestionDocumentalCCService = gestionDocumentalCCService;

        if (customerApi != null) {
            this.customerApi = customerApi;
        } else {
            this.customerApi = new CustomerApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }

        if (phonelinesApi != null) {
            this.phonelinesApi = phonelinesApi;
        } else {
            this.phonelinesApi = new PhonelinesApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }

        if (servicesApi != null) {
            this.servicesApi = servicesApi;
        } else {
            this.servicesApi = new ServicesApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO cliente) {
        Optional<ClienteAtributoCCDTO> externalID = cliente.getAttribute(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID);

        return (externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue()));
    }

    @Override
    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            CustomersCreateResponse customersCreateResponse = customerApi.apiV1CustomersPost(GetAccountRequest.from.customer(cliente), sessionId);

            customerExternalIdPersistir(cliente, customersCreateResponse.getId().toString());

            return customersCreateResponse.getId().toString();
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            Optional<ClienteAtributoCCDTO> idClienteFinetwork = customer
                    .getAttribute(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID);
            if (!idClienteFinetwork.isPresent())
                return false;

            // El API si no encuentra la MSISD lanza un error, por lo que será en el catch mirando la descripción donde
            // tendremos que ver si es un error o es que no se ha encontrado el MSISD
            phonelinesApi.apiV1PhonelineSearchByMsisdnGet(sessionId, msisdn);

            return true;
        } catch (ApiException apiEx) {
            if (apiEx.getCode() == 404) {
                return false;
            } else {
                throw new DataErrorException(apiEx.getResponseBody(), apiEx);
            }
        }

    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo lineInfo) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            List<Phoneline> listPhoneline = customerApi.apiV1CustomersCustomerIdServicesGet(sessionId, lineInfo.getCustomerId());

            lineInfo.setStatus(LineInfo.Status.IN_PROGRESS);

            for (Phoneline iPhoneline : listPhoneline) {
                if (iPhoneline.getId().toString().equals(lineInfo.getId())) {
                    if (iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_ACTIVADO)) {
                        lineInfo.setStatus(LineInfo.Status.ACTIVE);
                        lineInfo.setPhone(iPhoneline.getMsisdn());
                        break;
                    } else if (iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_PORTABILIDAD_CANCELADA)
                            || iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_PORTABILIDAD_RECHAZADA)
                            || iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_PORTABILIDAD_ERROR)
                            || iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_CANCELADO)) {
                        lineInfo.setStatus(LineInfo.Status.REJECTED);
                        lineInfo.setPhone(iPhoneline.getMsisdn());
                        break;
                    } else if (iPhoneline.getCurrentStatus().getName().trim().equals(PHONELINE_STATUS_BAJA)) {
                        lineInfo.setStatus(LineInfo.Status.LOW);
                        lineInfo.setPhone(iPhoneline.getMsisdn());
                        break;
                    }
                }
            }

            return Optional.of(lineInfo);
        } catch (ApiException apiEx) {
            if (apiEx.getCode() == 404) {
                return Optional.empty();
            } else {
                throw new DataErrorException(apiEx.getResponseBody(), apiEx);
            }
        }
    }

    private Integer fileUpload(AbonadosCCDTO abonado, String iccid) throws DataErrorException, DataRuleException, IOException, ApiException {
        GestionDocumentalCCDTO gestionDocumental = new GestionDocumentalCCDTO();
        gestionDocumental.setTipo("FINETWORK");
        gestionDocumental.setCodAbonado(abonado.getId());

        List<GestionDocumentalCCDTO> listGestionDocumental = gestionDocumentalCCService.find(gestionDocumental);

        if (listGestionDocumental.isEmpty()) {
            throw new DataErrorException("Falta documento FINETWORK");
        }

        if (listGestionDocumental.size() > 1) {
            throw new DataErrorException("Existe más de un documento FINETWORK para el abonado");
        }

        String sessionId = authenticationService.login();

        StreamDTO stream = gestionDocumentalCCService.file(listGestionDocumental.get(0));

        File file = new File(System.getProperty("java.io.tmpdir"), iccid + stream.getName());

        FileUtils.writeByteArrayToFile(file, stream.getStream());

        ServicesFileUploadResponse servicesFileUploadResponse = servicesApi.apiV1ServicesUploadPost(file, sessionId);

        Files.delete(file.toPath());

        return servicesFileUploadResponse.getId();
    }

    @Override
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Map<Long, String> attributes = abonado.getAttributeMap();
            Integer approvalDocumentId = fileUpload(abonado, attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            String sessionId = authenticationService.login();

            ServicesNewlineRequest servicesNewlineRequest = new ServicesNewlineRequest();
            servicesNewlineRequest.setCustomerId(
                    Integer.parseInt(cliente.getAttribute(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID).get().getValue()));
            servicesNewlineRequest.setIccId(attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            servicesNewlineRequest.setProductId(searchProduct(abonado));
            servicesNewlineRequest.setShopId(this.shopId);

            if (attributes.containsKey(Constantes.Atributos.Telefonia.Finetwork.MOVIL_TIENDA)) {
                servicesNewlineRequest.setShopId(Integer.parseInt(attributes.get(Constantes.Atributos.Telefonia.Finetwork.MOVIL_TIENDA)));
            } else {
                servicesNewlineRequest.setShopId(this.shopId);
            }

            servicesNewlineRequest.setApprovalDocument(approvalDocumentId);

            Phoneline phoneline = servicesApi.apiV1ServicesNewlinePost(servicesNewlineRequest, sessionId);

            return Optional.of(phoneline.getId().toString());
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        } catch (DataRuleException | IOException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            Map<Long, String> attributes = abonado.getAttributeMap();

            Integer approvalDocumentId = fileUpload(abonado, attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            String sessionId = authenticationService.login();

            ServicesPortabilityRequest servicesPortabilityRequest = new ServicesPortabilityRequest();
            servicesPortabilityRequest.setCustomerId(
                    Integer.parseInt(cliente.getAttribute(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID).get().getValue()));

            servicesPortabilityRequest.setDonorOperatorId(Integer.parseInt(attributes.get(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE)));
            servicesPortabilityRequest.setOldIccId(attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE));
            servicesPortabilityRequest.setIccId(attributes.get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
            servicesPortabilityRequest.setMsisdn(abonado.getTxtTerminal());
            servicesPortabilityRequest.setProductId(searchProduct(abonado));

            if (attributes.containsKey(Constantes.Atributos.Telefonia.Finetwork.MOVIL_TIENDA)) {
                servicesPortabilityRequest.setShopId(Integer.parseInt(attributes.get(Constantes.Atributos.Telefonia.Finetwork.MOVIL_TIENDA)));
            } else {
                servicesPortabilityRequest.setShopId(this.shopId);
            }

            servicesPortabilityRequest.setApprovalDocument(approvalDocumentId);

            ServicesPortabilityResponse servicesPortabilityResponse = servicesApi.apiV1ServicesPortabilityPost(servicesPortabilityRequest, sessionId);

            return Optional.of(servicesPortabilityResponse.getPhoneline().getId().toString());
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        } catch (DataRuleException | IOException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    private Integer searchProduct(AbonadosCCDTO abonado) throws DataErrorException {
        Map<Long, ServicioFinetworkPRDTO> serviciosDisponibles = null;

        try {
            serviciosDisponibles = serviciosContratablesFinetwork.serviciosDisponibles();
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(servicioContratado.getServicio().getId())) {
                return serviciosDisponibles.get(servicioContratado.getServicio().getId()).getIdFinetwork();
            }
        }
        throw new DataErrorException("No existe la relación entre el servicio contratado en Gossan y Finetwork");
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, ServicioFinetworkPRDTO> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratablesFinetwork.serviciosDisponibles();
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
    public Optional<String> getCustomerId(ClienteCCDTO customer) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID);

        if (attribute.isPresent()) {
            return Optional.of(attribute.get().getValue());
        } else {
            return Optional.empty();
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
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}
