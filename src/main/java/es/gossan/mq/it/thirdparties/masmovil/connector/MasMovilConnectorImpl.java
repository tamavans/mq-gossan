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

import com.google.gson.JsonParser;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.pr.MasMovilTarifTypeEnum;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.masmovil.client.ApiClient;
import es.gossan.it.masmovil.client.ApiException;
import es.gossan.it.masmovil.client.api.ActivoApi;
import es.gossan.it.masmovil.client.api.CuentaApi;
import es.gossan.it.masmovil.client.api.OrdenApi;
import es.gossan.it.masmovil.client.model.AccountsResponse;
import es.gossan.it.masmovil.client.model.AssetsResponse;
import es.gossan.it.masmovil.client.model.NewLineRequest;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoAdditionalBonds;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoPromotions;
import es.gossan.it.masmovil.client.model.OrderListRows;
import es.gossan.it.masmovil.client.model.OrdersResponse;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class MasMovilConnectorImpl extends PhoneAPIConnector {

    private static final int CONNECTION_TIMEOUT = 60_000 * 15;
    public static final String STATUS_CANCEL = "Cancelada";
    public static final String STATUS_COMPLETED = "Completada";
    public static final Long DEFAULT_ROWS_PER_PAGE = 100l;
    public static final Long DEFAULT_ACTUAL_PAGE = 1l;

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
    private CuentaApi cuentaApi;
    private ActivoApi activoApi;
    private OrdenApi orderApi;
    // private QueryUtilApi catalogService = null;

    private String urlService = null;
    private boolean debug = true;

    public MasMovilConnectorImpl(String url, ServiciosContratablesMasMovil serviciosContratablesMasMovil,
            AuthenticationService authenticationService) {
        this(url, serviciosContratablesMasMovil, authenticationService, null, null, null);
    }

    public MasMovilConnectorImpl(String url, ServiciosContratablesMasMovil serviciosContratablesMasMovil, AuthenticationService authenticationService,
            CuentaApi cuentaApi, ActivoApi activoApi, OrdenApi orderApi) {

        this.urlService = url;
        this.serviciosContratablesMasMovil = serviciosContratablesMasMovil;
        this.authenticationService = authenticationService;

        if (cuentaApi == null)
            this.cuentaApi = new CuentaApi(
                    new ApiClient(urlService).setDebugging(debug).setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
        else
            this.cuentaApi = cuentaApi;

        if (activoApi == null)
            this.activoApi = new ActivoApi(
                    new ApiClient(urlService).setDebugging(debug).setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
        else
            this.activoApi = activoApi;

        if (orderApi == null)
            this.orderApi = new OrdenApi(
                    new ApiClient(urlService).setDebugging(debug).setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
        else
            this.orderApi = orderApi;
    }

    @Override
    public Optional<String> getCustomerId(ClienteCCDTO cliente) throws DataErrorException {
        Optional<ClienteAtributoCCDTO> attribute = cliente.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        if (attribute.isPresent()) {
            return Optional.of(attribute.get().getValue());
        } else {
            Optional<String> customerId = findCustomer(cliente);

            if (customerId.isPresent()) {
                addCustomerAtributo(cliente, Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID, customerId.get());
            }

            return customerId;
        }
    }

    private Optional<String> findCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();

            AccountsResponse accountsResponse = cuentaApi.getAccountList(sessionId, DEFAULT_ROWS_PER_PAGE, DEFAULT_ACTUAL_PAGE,
                    cliente.getTxtIndfiscal());

            if (accountsResponse.getRows() == null || accountsResponse.getRows().isEmpty())
                return Optional.empty();
            else
                return Optional.of(accountsResponse.getRows().get(0).getId());
        } catch (Exception ex) {
            throw new DataErrorException(ex);
        }
    }

    @Override
    public boolean existsCustomerId(ClienteCCDTO customer) {
        Optional<ClienteAtributoCCDTO> externalID = customer.getAttribute(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID);

        return externalID.isPresent() && StringUtils.isNotBlank(externalID.get().getValue());
    }

    @Override
    public String createCustomer(ClienteCCDTO cliente) throws DataErrorException {
        try {
            String sessionId = authenticationService.login();
            String accountId = cuentaApi.addAccount(sessionId, GetAccountRequest.from.customer(cliente));

            addCustomerAtributo(cliente, Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID, accountId);

            return accountId;
        } catch (ApiException apiEx) {
            throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
    }

    @Override
    public boolean existsLine(ClienteCCDTO customer, String msisdn) throws DataErrorException {
        Optional<String> customerId = getCustomerId(customer);

        if (!customerId.isPresent()) {
            throw new DataErrorException("No se ha podido obtener el identificador del cliente en Masmóvil");
        }

        String sessionId = authenticationService.login();

        try {
            AssetsResponse phoneAssets = activoApi.getAssetList(sessionId, new BigDecimal(DEFAULT_ROWS_PER_PAGE), new BigDecimal(DEFAULT_ACTUAL_PAGE),
                    msisdn, null, null);
            if (phoneAssets != null && phoneAssets.getRows() != null && !phoneAssets.getRows().isEmpty())
                return true;
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != 404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        try {
            OrdersResponse phone = cuentaApi.getOrderHierarchy(sessionId, customerId.get(), DEFAULT_ROWS_PER_PAGE, DEFAULT_ACTUAL_PAGE, msisdn, null,
                    null);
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

    @Override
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
        Optional<OrderListRows> order;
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
            return Optional.of(orderApi.getOIById(sessionId, filter.getId()));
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

            OrdersResponse rows = cuentaApi.getOrderHierarchy(sessionId, filter.getCustomerId(), DEFAULT_ROWS_PER_PAGE, DEFAULT_ACTUAL_PAGE,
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
        Optional<String> customerId = getCustomerId(cliente);

        if (!customerId.isPresent()) {
            throw new DataErrorException("No se ha podido obtener el identificador del cliente en Masmóvil");
        }

        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(UUID.randomUUID().toString());
        NewLineRequestLineInfo newLine = new NewLineRequestLineInfo();
        requestNewLine.setLineInfo(Collections.singletonList(newLine));

        newLine.setIccid(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        newLine.setIdLine(String.valueOf(MasMovilCounter.nextId()));

        configureProduct(abonado, newLine);

        return createLine(customerId.get(), requestNewLine);
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        Optional<String> customerId = getCustomerId(cliente);

        if (!customerId.isPresent()) {
            throw new DataErrorException("No se ha podido obtener el identificador del cliente en Masmóvil");
        }

        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(MasMovilCounter.nextId());

        NewLineRequestLineInfo newLine = GetNewLineRequest.from.subscriber(cliente, abonado);
        requestNewLine.setLineInfo(Collections.singletonList(newLine));
        newLine.setIdLine(String.valueOf(MasMovilCounter.nextId()));

        configureProduct(abonado, newLine);

        return createLine(customerId.get(), requestNewLine);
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
                    if (srvMasMovil.getIndTarifa() != null && srvMasMovil.getIndTarifa().intValue() == MasMovilTarifTypeEnum.TARIFA.ordinal()) {
                        newLine.getProductInfo().setId(srvMasMovil.getRefMasMovil());
                    } else if (srvMasMovil.getIndTarifa() != null
                            && srvMasMovil.getIndTarifa().intValue() == MasMovilTarifTypeEnum.PROMOCION.ordinal()) {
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
            cuentaApi.addOrderItem(sessionId, idClienteMasMovil, newLine);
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

    @Override
    public void updateLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        throw new DataErrorException("No implementado");
    }

    @Override
    public void changeCustomer(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException {
        // No hacemos nada
    }

    @Override
    public void setRiskLimit(AbonadosCCDTO abonado) throws DataErrorException {
        // No hacemos nada
    }
}
