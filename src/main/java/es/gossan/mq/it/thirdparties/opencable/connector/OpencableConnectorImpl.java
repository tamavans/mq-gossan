package es.gossan.mq.it.thirdparties.opencable.connector;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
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
import es.gossan.common.dto.app.pr.OpencableServicioTipoEnum;
import es.gossan.common.dto.app.pr.ServicioOpencablePRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.opencable.client.ApiClient;
import es.gossan.it.opencable.client.ApiException;
import es.gossan.it.opencable.client.api.CustomersApi;
import es.gossan.it.opencable.client.api.omv.LinesApi;
import es.gossan.it.opencable.client.api.omv.MsisdnsApi;
import es.gossan.it.opencable.client.model.AssignedMsisdn;
import es.gossan.it.opencable.client.model.Bondcall;
import es.gossan.it.opencable.client.model.Customer;
import es.gossan.it.opencable.client.model.DataPlan;
import es.gossan.it.opencable.client.model.Language;
import es.gossan.it.opencable.client.model.LineProfile;
import es.gossan.it.opencable.client.model.OmvLine;
import es.gossan.it.opencable.client.model.Simcard;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.opencable.actions.ServiciosContratablesOpencable;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class OpencableConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    private ServiciosContratablesOpencable serviciosContratablesOpencable;
    private AuthenticationService authenticationService;
    private CustomersApi customersApi;
    private LinesApi linesApi;
    private MsisdnsApi msisdnsApi;
    private boolean debug = true;

    public OpencableConnectorImpl(String url, ServiciosContratablesOpencable serviciosContratablesOpencable,
            AuthenticationService authenticationService) {
        this(url, serviciosContratablesOpencable, authenticationService, null, null, null);
    }

    public OpencableConnectorImpl(String url, ServiciosContratablesOpencable serviciosContratablesOpencable,
            AuthenticationService authenticationService, CustomersApi customersApi, LinesApi linesApi, MsisdnsApi msisdnsApi) {
        this.serviciosContratablesOpencable = serviciosContratablesOpencable;
        this.authenticationService = authenticationService;

        if (customersApi != null) {
            this.customersApi = customersApi;
        } else {
            this.customersApi = new CustomersApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }

        if (linesApi != null) {
            this.linesApi = linesApi;
        } else {
            this.linesApi = new LinesApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }

        if (msisdnsApi != null) {
            this.msisdnsApi = msisdnsApi;
        } else {
            this.msisdnsApi = new MsisdnsApi(
                    new ApiClient().setBasePath(url).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO cliente) {
        Optional<ClienteAtributoCCDTO> externalID = cliente.getAttribute(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID);

        return (externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue()));
    }

    @Override
    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            customersApi.create(sessionId, GetAccountRequest.from.customer(cliente));

            return getCustomerId(cliente).orElseThrow(() -> new DataErrorException("Cliente no creado"));
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            Optional<ClienteAtributoCCDTO> idClienteOpencable = customer
                    .getAttribute(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID);
            if (!idClienteOpencable.isPresent())
                return false;

            OmvLine omvLine = new OmvLine();
            omvLine.setMsisdn(msisdn.startsWith("34") ? msisdn : "34" + msisdn);
            Customer customerOpenCable = new Customer();
            customerOpenCable.setId(Integer.parseInt(idClienteOpencable.get().getValue()));
            omvLine.setCustomer(customerOpenCable);

            List<OmvLine> lines = linesApi.list(sessionId, omvLine);

            return lines != null && !lines.isEmpty() && lines.get(0) != null;
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }

    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo lineInfo) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            OmvLine omvLine = new OmvLine();
            Simcard sim = new Simcard();
            sim.setIccid(lineInfo.getIccid());
            omvLine.setSimcard(sim);
            Customer customerOpenCable = new Customer();
            customerOpenCable.setId(Integer.parseInt(lineInfo.getCustomerId()));
            omvLine.setCustomer(customerOpenCable);

            List<OmvLine> lineList = linesApi.list(sessionId, omvLine);

            if (lineList.isEmpty()) {
                return Optional.empty();
            }

            lineInfo.setStatus(LineInfo.Status.IN_PROGRESS);
            if (StringUtils.equalsIgnoreCase("ALTA", lineList.get(0).getStatus())) {
                if (lineList.get(0).getStartDate() != null) {
                    lineInfo.setStatus(LineInfo.Status.ACTIVE);
                    lineInfo.setPhone(
                            lineList.get(0).getMsisdn().startsWith("34") ? lineList.get(0).getMsisdn().substring(2) : lineList.get(0).getMsisdn());

                    Calendar calendar = Calendar.getInstance();
                    calendar.setTime(lineList.get(0).getStartDate());

                    lineInfo.setPortDate(
                            LocalDate.of(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH)));
                }

                return Optional.of(lineInfo);
            } else if (StringUtils.equalsIgnoreCase("BAJA", lineList.get(0).getStatus())
                    || StringUtils.equalsIgnoreCase("BAJAP", lineList.get(0).getStatus())) {
                lineInfo.setStatus(LineInfo.Status.LOW);

                return Optional.of(lineInfo);
            } else {
                return Optional.empty();
            }
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    @Override
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            OmvLine omvLine = new OmvLine();

            omvLine.setMsisdn(this.searchFreePhoneNumber());

            Customer customerOpenCable = new Customer();
            customerOpenCable.setId(
                    Integer.parseInt(cliente.getAttribute(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID).get().getValue()));
            omvLine.setCustomer(customerOpenCable);

            Simcard simcard = new Simcard();
            simcard.setIccid(abonado.getAttribute(Constantes.Atributos.Telefonia.MOVIL_ICCID).get());
            omvLine.setSimcard(simcard);

            Language language = new Language();
            language.setId(6); // CASTELLANO ASÉPTICO
            omvLine.setLanguage(language);

            LineProfile lineProfile = new LineProfile();
            lineProfile.setProfileId(2); // POSTPAGO
            omvLine.setLineProfile(lineProfile);

            omvLine.setDataplan(searchDataPlan(abonado));
            omvLine.setBondcallColection(searchBondcallColection(abonado));
            omvLine.setStartDate(new Date());
            omvLine.setRisk(30);
            omvLine.setRiskServiceDisable(false);

            linesApi.create(sessionId, omvLine);

            return Optional.empty();
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        return Optional.empty();
    }

    private DataPlan searchDataPlan(AbonadosCCDTO abonado) throws DataErrorException {
        Map<Long, List<ServicioOpencablePRDTO>> serviciosDisponibles = null;
        DataPlan dataPlan = null;

        try {
            serviciosDisponibles = serviciosContratablesOpencable.serviciosDisponibles();
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }

        for (AbonadoServicioCCDTO abonadoServicio : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(abonadoServicio.getServicio().getId())) {
                for (ServicioOpencablePRDTO servicioOpencable : serviciosDisponibles.get(abonadoServicio.getServicio().getId())) {
                    if (servicioOpencable.getIndTipo() == OpencableServicioTipoEnum.BONO_DATOS.ordinal()) {
                        dataPlan = new DataPlan();
                        dataPlan.setDataPlanId(servicioOpencable.getIdOpencable());
                    }
                }
            }
        }

        return dataPlan;
    }

    private List<Bondcall> searchBondcallColection(AbonadosCCDTO abonado) throws DataErrorException {
        Map<Long, List<ServicioOpencablePRDTO>> serviciosDisponibles = null;
        List<Bondcall> listBondcall = new ArrayList<>();

        try {
            serviciosDisponibles = serviciosContratablesOpencable.serviciosDisponibles();
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }

        for (AbonadoServicioCCDTO abonadoServicio : abonado.getServicios()) {
            if (serviciosDisponibles.containsKey(abonadoServicio.getServicio().getId())) {
                for (ServicioOpencablePRDTO servicioOpencable : serviciosDisponibles.get(abonadoServicio.getServicio().getId())) {
                    if (servicioOpencable.getIndTipo() == OpencableServicioTipoEnum.BONO_VOZ.ordinal()) {
                        Bondcall bondcall = new Bondcall();
                        bondcall.setBoncallId(servicioOpencable.getIdOpencable());
                        listBondcall.add(bondcall);
                    }
                }
            }
        }

        return listBondcall;
    }

    @Override
    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioOpencablePRDTO>> serviciosDisponibles = null;
        try {
            serviciosDisponibles = serviciosContratablesOpencable.serviciosDisponibles();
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
    public Optional<String> getCustomerId(ClienteCCDTO cliente) throws DataErrorException {
        try {
            Optional<ClienteAtributoCCDTO> attribute = cliente.getAttribute(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID);

            if (attribute.isPresent()) {
                return Optional.of(attribute.get().getValue());
            } else {
                String sessionId = authenticationService.login();
                Customer customer = new Customer();
                customer.setNifcif(cliente.getTxtIndfiscal());

                List<Customer> listCustomer = customersApi.list(sessionId, customer);

                if (!listCustomer.isEmpty()) {
                    customerExternalIdPersistir(cliente, listCustomer.get(0).getId().toString());
                    return Optional.of(listCustomer.get(0).getId().toString());
                } else {
                    return Optional.empty();
                }
            }
        } catch (ApiException apiEx) {
            throw new DataErrorException(apiEx.getResponseBody(), apiEx);
        }
    }

    private String searchFreePhoneNumber() throws ApiException, DataErrorException {
        String sessionId = authenticationService.login();

        List<AssignedMsisdn> listMsisdn = msisdnsApi.listAll(sessionId);

        for (AssignedMsisdn msisdn : listMsisdn) {
            if (msisdn.getStatus().equalsIgnoreCase("LIBRE")) {
                return msisdn.getMsisdn();
            }
        }

        throw new DataErrorException("No existen números de teléfonos libres");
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
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}
