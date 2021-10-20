package es.gossan.mq.it.thirdparties.masmovil.connector;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import com.google.gson.JsonParser;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.masmovil.client.ApiClient;
import es.gossan.it.masmovil.client.ApiException;
import es.gossan.it.masmovil.client.api.ActivoApi;
import es.gossan.it.masmovil.client.api.CuentaApi;
import es.gossan.it.masmovil.client.api.OrdenApi;
import es.gossan.it.masmovil.client.model.AssetsResponse;
import es.gossan.it.masmovil.client.model.NewLineRequest;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoAdditionalBonds;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoPromotions;
import es.gossan.it.masmovil.client.model.OrderListRows;
import es.gossan.it.masmovil.client.model.OrdersResponse;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class MasMovilConnectorImpl implements PhoneAPIConnector {

    @Autowired
    private ClienteAtributoCCService clienteAtributoCCService;

    static final String STATUS_CANCEL = "Cancelada";
    static final String STATUS_COMPLETED = "Completada";
    static final Long DEFAULT_ROWS_PER_PAGE = 100l;
    static final Long DEFAULT_ACTUAL_PAGE = 1l;

    static final DateTimeFormatter DATE_FORMAT = new DateTimeFormatterBuilder()
            // date/time
            .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            // offset (hh:mm - "+00:00" when it's zero)
            .optionalStart().appendOffset("+HH:MM", "+00:00").optionalEnd()
            // offset (hhmm - "+0000" when it's zero)
            .optionalStart().appendOffset("+HHMM", "+0000").optionalEnd()
            // offset (hh - "Z" when it's zero)
            .optionalStart().appendOffset("+HH", "Z").optionalEnd()
            // create formatter
            .toFormatter();

    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;

    private AuthenticationService authenticationService;
    private CuentaApi accountService;
    private ActivoApi assetsService;
    private OrdenApi orderService;
    // private QueryUtilApi catalogService = null;

    private String urlService = null;
    private boolean debug = true;

    public MasMovilConnectorImpl(String url, ServiciosContratablesMasMovil serviciosContratablesMasMovil,
            AuthenticationService authenticationService) {
        this(url, serviciosContratablesMasMovil, authenticationService, null, null, null);
    }

    public MasMovilConnectorImpl(String url, ServiciosContratablesMasMovil serviciosContratablesMasMovil, AuthenticationService authenticationService,
            CuentaApi accountService, ActivoApi assetsService, OrdenApi orderService) {
        this.urlService = url;
        this.serviciosContratablesMasMovil = serviciosContratablesMasMovil;
        this.authenticationService = authenticationService;
        this.accountService = accountService;
        this.assetsService = assetsService;
        this.orderService = orderService;
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO customer) {
        Optional<ClienteAtributoCCDTO> attribute = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        if (attribute.isPresent()) {
            return Optional.of(attribute.get().getValue());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO customer) {
        Optional<ClienteAtributoCCDTO> externalID = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);
        return externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue());
    }

    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();
            String accountId = accountService().addAccount(sessionId, GetAccountRequest.from.customer(cliente));

            customerExternalIdPersistir(cliente, accountId);

            return accountId;
        } catch (ApiException apiEx) {
            throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {

        String sessionId = authenticationService.login();

        Optional<ClienteAtributoCCDTO> idClienteMasMovil = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);
        if (!idClienteMasMovil.isPresent())
            return false;

        try {
            AssetsResponse phoneAssets = assetsService().getAssetList(sessionId, new BigDecimal(DEFAULT_ROWS_PER_PAGE),
                    new BigDecimal(DEFAULT_ACTUAL_PAGE), msisdn, null, null);
            if (phoneAssets != null && phoneAssets.getRows() != null && !phoneAssets.getRows().isEmpty())
                return true;
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != 404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        try {
            OrdersResponse phone = accountService().getOrderHierarchy(sessionId, idClienteMasMovil.get().getValue(), DEFAULT_ROWS_PER_PAGE,
                    DEFAULT_ACTUAL_PAGE, msisdn, null, null);
            if (phone != null && phone.getRows() != null && !phone.getRows().isEmpty())

                return phone.getRows().stream()
                        .filter(row -> !row.getStatus().equalsIgnoreCase(STATUS_COMPLETED) && !row.getStatus().equalsIgnoreCase(STATUS_CANCEL))
                        .count() > 0;
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != 404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        return false;
    }

    public boolean hasContractableServices(List<AbonadoServicioCCDTO> serviciosContratados) throws DataErrorException {
        Map<Long, List<ServicioMasMovilPRDTO>> relacionServiciosMasMovil = null;
        try {
            relacionServiciosMasMovil = serviciosContratablesMasMovil.serviciosDisponibles();
        } catch (DataRuleException e) {
            throw new DataErrorException(e);
        }
        for (AbonadoServicioCCDTO servicio : serviciosContratados) {
            if (relacionServiciosMasMovil.containsKey(servicio.getServicio().getId()))
                return true;
        }
        return false;
    }

    @Override
    public Optional<LineInfo> statusLine(LineInfo filter) throws DataErrorException {
        Optional<OrderListRows> order = Optional.empty();
        if (StringUtils.isNotBlank(filter.getId())) {
            order = statusLineOrderId(filter);
        } else {
            order = statusLineIccid(filter);
        }

        if (order.isPresent()) {
            LineInfo.Status status = LineInfo.Status.IN_PROGRESS;
            if (StringUtils.equalsIgnoreCase(STATUS_COMPLETED, order.get().getStatus())) {
                status = LineInfo.Status.ACTIVE;
            } else if (StringUtils.equalsIgnoreCase(STATUS_CANCEL, order.get().getStatus())) {
                status = LineInfo.Status.REJECTED;
            }
            LineInfo lineInfo = new LineInfo(filter.getAction(), status, order.get().getPhone());
            lineInfo.setCustomerId(order.get().getAccountId());
            lineInfo.setIccid(order.get().getSimAttributes().getICCID());
            lineInfo.setId(order.get().getId());

            return Optional.of(lineInfo);
        }
        return Optional.empty();

    }

    private Optional<OrderListRows> statusLineOrderId(LineInfo filter) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();
            return Optional.of(ordenService().getOIById(sessionId, filter.getId()));
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != 404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        return Optional.empty();
    }

    private Optional<OrderListRows> statusLineIccid(LineInfo filter) throws DataErrorException {
        try {

            String sessionId = authenticationService.login();

            org.threeten.bp.LocalDate noEndDate = null;
            org.threeten.bp.LocalDate initDate = null;

            if (filter.getPortDate() != null) {
                initDate = org.threeten.bp.LocalDate.of(filter.getPortDate().getYear(), filter.getPortDate().getMonth().getValue(),
                        filter.getPortDate().getDayOfMonth());
            }

            OrdersResponse rows = accountService().getOrderHierarchy(sessionId, filter.getCustomerId(), DEFAULT_ROWS_PER_PAGE, DEFAULT_ACTUAL_PAGE,
                    filter.getPhone(), initDate, noEndDate);

            return rows.getRows().stream().filter(f -> f.getSimAttributes().getICCID().equalsIgnoreCase(filter.getIccid()))
                    .sorted(Comparator.comparing(OrderListRows::getCreatedDate).reversed()).findFirst();

        } catch (ApiException apiEx) {
            if (apiEx.getCode() != 404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(UUID.randomUUID().toString());
        NewLineRequestLineInfo newLine = new NewLineRequestLineInfo();
        requestNewLine.setLineInfo(Collections.singletonList(newLine));

        newLine.setIccid(abonado.getAttribute(Constantes.Atributos.Telefonia.MOVIL_ICCID).get());
        newLine.setIdLine(String.valueOf(MasMovilCounter.nextId()));

        configureProduct(abonado, newLine);

        return createLine(cliente.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID).get().getValue(), requestNewLine);
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {

        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(MasMovilCounter.nextId());

        NewLineRequestLineInfo newLine = GetNewLineRequest.from.subscriber(cliente, abonado);
        requestNewLine.setLineInfo(Collections.singletonList(newLine));
        newLine.setIdLine(String.valueOf(MasMovilCounter.nextId()));

        configureProduct(abonado, newLine);

        return createLine(cliente.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID).get().getValue(), requestNewLine);
    }

    private void configureProduct(AbonadosCCDTO abonado, NewLineRequestLineInfo newLine) throws DataErrorException {

        List<ServicioMasMovilPRDTO> serviciosAContratarEnMasMovil = null;
        Map<Long, List<ServicioMasMovilPRDTO>> serviciosDisponiblesMasMovil = null;
        try {
            serviciosDisponiblesMasMovil = serviciosContratablesMasMovil.serviciosDisponibles();
        } catch (DataRuleException dre) {
            throw new DataErrorException(dre);
        }

        newLine.setProductInfo(new NewLineRequestProductInfo());

        for (AbonadoServicioCCDTO servicioContratado : abonado.getServicios()) {
            if (serviciosDisponiblesMasMovil.containsKey(servicioContratado.getServicio().getId())) {
                serviciosAContratarEnMasMovil = serviciosDisponiblesMasMovil.get(servicioContratado.getServicio().getId());
                for (ServicioMasMovilPRDTO srvMasMovil : serviciosAContratarEnMasMovil) {
                    if (srvMasMovil.getIndTarifa() != null && srvMasMovil.getIndTarifa().intValue() == 1) {
                        newLine.getProductInfo().setId(srvMasMovil.getRefMasMovil());
                    } else if (srvMasMovil.getIndTarifa() != null && srvMasMovil.getIndTarifa().intValue() == 2) {
                        newLine.getProductInfo()
                                .addPromotionsItem(new NewLineRequestProductInfoPromotions().id(srvMasMovil.getRefMasMovil()).qty(BigDecimal.ONE));
                    } else {
                        newLine.getProductInfo().addAdditionalBondsItem(
                                new NewLineRequestProductInfoAdditionalBonds().id(srvMasMovil.getRefMasMovil()).qty(BigDecimal.ONE));
                    }
                }
            }
        }
    }

    private Optional<String> createLine(String idClienteMasMovil, NewLineRequest newLine) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();
            accountService().addOrderItem(sessionId, idClienteMasMovil, newLine);
            return Optional.empty();
        } catch (ApiException apiEx) {
            throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
    }

    private String extractMessageAPIError(ApiException apiEx) {
        if (StringUtils.isNotBlank(apiEx.getResponseBody())) {
            try {
                StringBuilder errorMessages = new StringBuilder();
                JsonParser.parseString(apiEx.getResponseBody()).getAsJsonArray().forEach(jsonObject -> {
                    jsonObject.getAsJsonObject().get("errors").getAsJsonArray()
                            .forEach(json -> errorMessages.append(json.getAsJsonObject().get("message").getAsString()).append(" "));
                });

                return errorMessages.toString();
            } catch (Exception ex) {
                return apiEx.getResponseBody();
            }
        }
        return apiEx.getMessage();
    }

    private CuentaApi accountService() {
        if (accountService == null)
            accountService = new CuentaApi(new ApiClient(urlService).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        return accountService;
    }

    private ActivoApi assetsService() {
        if (assetsService == null)
            assetsService = new ActivoApi(new ApiClient(urlService).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        return assetsService;
    }

    private OrdenApi ordenService() {
        if (orderService == null)
            orderService = new OrdenApi(new ApiClient(urlService).setDebugging(debug).setConnectTimeout(60_000 * 15).setReadTimeout(60_000 * 15));
        return orderService;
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
                attrCustomerExternalId.setAtributo(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID));
                attrCustomerExternalId.setValue(movilCustomerExternalId);
                clienteAtributoCCService.persistir(attrCustomerExternalId);
                customer.addAtribute(attrCustomerExternalId);
            }
        } catch (DataRuleException | DataErrorException e) {
            throw new DataErrorException(e);
        }
    }
}
