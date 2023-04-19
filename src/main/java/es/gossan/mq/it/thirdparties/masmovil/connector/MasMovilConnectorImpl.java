package es.gossan.mq.it.thirdparties.masmovil.connector;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonParser;
import com.squareup.okhttp.logging.HttpLoggingInterceptor;
import com.squareup.okhttp.logging.HttpLoggingInterceptor.Level;

import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.it.telefonia.masmovil.MasMovilConstantes;
import es.gossan.common.dto.app.pr.MasMovilTarifTypeEnum;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.masmovil.client.Configuration;
import es.gossan.it.masmovil.client.api.ActivoApi;
import es.gossan.it.masmovil.client.api.CuentaApi;
import es.gossan.it.masmovil.client.api.OrdenApi;
import es.gossan.it.masmovil.client.model.AccountsResponse;
import es.gossan.it.masmovil.client.model.AssetsResponse;
import es.gossan.it.masmovil.client.model.InlineResponse200;
import es.gossan.it.masmovil.client.model.NewLineRequest;
import es.gossan.it.masmovil.client.model.NewLineRequestLineInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfo;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoAdditionalBonds;
import es.gossan.it.masmovil.client.model.NewLineRequestProductInfoPromotions;
import es.gossan.it.masmovil.client.model.OrderListRows;
import es.gossan.it.masmovil.client.model.OrderListRows.StatusEnum;
import es.gossan.it.masmovil.client.model.OrdersResponse;
import es.gossan.it.rest.client.ApiException;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.service.PhoneAPIConnector;

public class MasMovilConnectorImpl extends PhoneAPIConnector {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final int HTTP_STATUS_CODE_404 = 404;
    private static final int HTTP_STATUS_CODE_400 = 400;
    private static final int CONNECTION_TIMEOUT = 60_000 * 15;
    public static final Long DEFAULT_ROWS_PER_PAGE = 100l;
    public static final Long DEFAULT_ACTUAL_PAGE = 1l;
    private static final String ERROR_NO_SE_HA_PODIDO_OBTENER_EL_IDENTIFICADOR_DEL_CLIENTE_EN_MASMOVIL = "No se ha podido obtener el identificador del cliente en MÁSMÓVIL";
    private static final int CONTROL_PORTABILIDAD_ORDEN_UNICA_RELANZAR_MENSAJE_MINUTOS = 30;
    private static final int CREATE_LINE_RELANZAR_MENSAJE_MINUTOS = 10;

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

        HttpLoggingInterceptor httpLoggingInterceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {

            @Override
            public void log(String message) {
                if (logger.isDebugEnabled())
                    logger.debug(message);
            }
        });
        httpLoggingInterceptor.setLevel(Level.BODY);

        if (cuentaApi == null) {
            this.cuentaApi = new CuentaApi(Configuration.getDefaultApiClient().setLoggingInterceptor(httpLoggingInterceptor).setDebugging(debug)
                    .setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
            this.cuentaApi.getApiClient().setBasePath(urlService);
        } else
            this.cuentaApi = cuentaApi;

        if (activoApi == null) {
            this.activoApi = new ActivoApi(Configuration.getDefaultApiClient().setLoggingInterceptor(httpLoggingInterceptor).setDebugging(debug)
                    .setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
            this.activoApi.getApiClient().setBasePath(urlService);
        } else
            this.activoApi = activoApi;

        if (orderApi == null) {
            this.orderApi = new OrdenApi(Configuration.getDefaultApiClient().setLoggingInterceptor(httpLoggingInterceptor).setDebugging(debug)
                    .setConnectTimeout(CONNECTION_TIMEOUT).setReadTimeout(CONNECTION_TIMEOUT));
            this.orderApi.getApiClient().setBasePath(urlService);
        } else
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
            cuentaApi.getApiClient().setApiKey(authenticationService.login());

            AccountsResponse accountsResponse = cuentaApi.getAccountList(new BigDecimal(DEFAULT_ROWS_PER_PAGE), new BigDecimal(DEFAULT_ACTUAL_PAGE),
                    cliente.getTxtIndfiscal());

            if (accountsResponse.getRows() == null || accountsResponse.getRows().isEmpty())
                return Optional.empty();
            else
                return Optional.of(accountsResponse.getRows().get(0).getId());
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
            else
                return Optional.empty();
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
            cuentaApi.getApiClient().setApiKey(authenticationService.login());

            String accountId = cuentaApi.addAccount(GetAccountRequest.from.customer(cliente));

            // Hay que dar tiempo al sistema para cree el cliente en THOR, según Másmóvil entre 20 y 30 segundos
            // 2022-11-30 se ha vuelto a producir el problema, nos indica que aumentemos la pausa a 60 segundos
            threadSleep(60000);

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
            return false;
        }

        activoApi.getApiClient().setApiKey(authenticationService.login());

        try {
            AssetsResponse phoneAssets = activoApi.getAssetList(new BigDecimal(DEFAULT_ROWS_PER_PAGE), new BigDecimal(DEFAULT_ACTUAL_PAGE), msisdn,
                    null, null, null);
            if (phoneAssets != null && phoneAssets.getRows() != null && !phoneAssets.getRows().isEmpty()) {
                return phoneAssets.getRows().stream().filter(row -> row.getStatus() != null && !row.getStatus().equals("Baja")).count() > 0;
            }
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        try {
            cuentaApi.getApiClient().setApiKey(authenticationService.login());

            OrdersResponse ordersResponse = cuentaApi.getOrderHierarchy(customerId.get(), new BigDecimal(DEFAULT_ROWS_PER_PAGE),
                    new BigDecimal(DEFAULT_ACTUAL_PAGE), msisdn, null, null);

            if (ordersResponse != null && ordersResponse.getRows() != null && !ordersResponse.getRows().isEmpty()) {
                return ordersResponse.getRows().stream()
                        .filter(row -> row.getStatus() != null && !row.getStatus().equals(OrderListRows.StatusEnum.COMPLETADA)
                                && !row.getStatus().equals(OrderListRows.StatusEnum.CANCELADA)
                                && !row.getStatus().equals(OrderListRows.StatusEnum.ERROR))
                        .count() > 0;
            }
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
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
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(MasMovilConstantes.Formatos.FECHA_PORTABILIDAD);

            filter.setStatus(LineInfo.Status.IN_PROGRESS);

            Optional<InlineResponse200> inlineResponse = statusLineOrderId(filter.getId());

            if (filter.getAction().equals(LineInfo.Action.NEW_LINE)) {

                if (inlineResponse.isPresent()) {
                    if (inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.COMPLETADA)) {
                        filter.setPhone(inlineResponse.get().getOrderDetail().getPhone());
                        filter.setStatus(LineInfo.Status.ACTIVE);
                        Calendar ventana = Calendar.getInstance();
                        ventana.setTime(sdf.parse(inlineResponse.get().getOrderDetail().getLastModifiedDate().substring(0, 10)));
                        filter.setDate(LocalDate.of(ventana.get(Calendar.YEAR), ventana.get(Calendar.MONTH) + 1, ventana.get(Calendar.DAY_OF_MONTH)));
                    } else if (inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.CANCELADA)
                            || inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.ERROR)) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                        filter.setStatusDetail(determinarSatusDetail(inlineResponse.get()));
                    }
                }
            } else {

                if (inlineResponse.isPresent()) {
                    if (inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.COMPLETADA)) {
                        filter.setPhone(inlineResponse.get().getOrderDetail().getPhone());

                        Calendar ventana = Calendar.getInstance();

                        if (inlineResponse.get().getOrderDetail().getFechaPortabilidad() != null) {
                            ventana.setTime(sdf.parse(inlineResponse.get().getOrderDetail().getFechaPortabilidad().substring(0, 10)));
                        } else {
                            ventana.setTime(sdf.parse(inlineResponse.get().getOrderDetail().getLastModifiedDate().substring(0, 10)));
                        }

                        filter.setDate(LocalDate.of(ventana.get(Calendar.YEAR), ventana.get(Calendar.MONTH) + 1, ventana.get(Calendar.DAY_OF_MONTH)));
                        filter.setStatus(LineInfo.Status.ACTIVE);
                    } else if (inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.CANCELADA)
                            || inlineResponse.get().getOrderDetail().getStatus().equals(OrderListRows.StatusEnum.ERROR)) {
                        filter.setStatus(LineInfo.Status.REJECTED);
                        filter.setStatusDetail(determinarSatusDetail(inlineResponse.get()));
                    }
                }
            }

            return Optional.of(filter);
        } catch (ParseException e) {
            throw new DataErrorException(e.getMessage(), e);
        }
    }

    private String determinarSatusDetail(InlineResponse200 inlineResponse) {
        if (inlineResponse != null && inlineResponse.getOrderDetail() != null) {
            StringBuilder statusDetail = new StringBuilder();

            if (StringUtils.isNoneBlank(inlineResponse.getOrderDetail().getDetalleEstado())) {
                statusDetail.append(inlineResponse.getOrderDetail().getDetalleEstado());
            }

            if (StringUtils.isNoneBlank(inlineResponse.getOrderDetail().getSubmotivoCancelacion())) {

                if (StringUtils.isNoneBlank(statusDetail.toString())) {
                    statusDetail.append(" - ");
                }

                statusDetail.append(inlineResponse.getOrderDetail().getSubmotivoCancelacion());
            }

            if (StringUtils.isNoneBlank(statusDetail.toString())) {
                return statusDetail.toString();
            } else {
                return "No se ha podido determinar el motivo, contacte con MÁSMÓVIL";
            }
        }

        return null;
    }

    private Optional<InlineResponse200> statusLineOrderId(String orderId) throws DataErrorException {
        try {
            orderApi.getApiClient().setApiKey(authenticationService.login());
            return Optional.of(orderApi.getOIById(orderId));
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> createNewLine(ClienteCCDTO cliente, AbonadosCCDTO abonado) throws DataErrorException, RelaunchMessageException {
        Optional<String> customerId = getCustomerId(cliente);

        if (!customerId.isPresent()) {
            throw new DataErrorException(ERROR_NO_SE_HA_PODIDO_OBTENER_EL_IDENTIFICADOR_DEL_CLIENTE_EN_MASMOVIL);
        }

        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(MasMovilCounter.nextId());
        NewLineRequestLineInfo newLine = new NewLineRequestLineInfo();
        requestNewLine.setLineInfo(Collections.singletonList(newLine));

        newLine.setIccid(abonado.getAttributeMap().get(Constantes.Atributos.Telefonia.MOVIL_ICCID));
        newLine.setIdLine(String.valueOf(MasMovilCounter.nextId()));

        configureProduct(abonado, newLine);

        return createLine(customerId.get(), requestNewLine);
    }

    @Override
    public Optional<String> createPortLine(ClienteCCDTO cliente, AbonadosCCDTO abonado)
            throws DataErrorException, RelaunchMessageException, DataRuleException {
        Optional<String> customerId = getCustomerId(cliente);

        if (!customerId.isPresent()) {
            throw new DataErrorException(ERROR_NO_SE_HA_PODIDO_OBTENER_EL_IDENTIFICADOR_DEL_CLIENTE_EN_MASMOVIL);
        }

        NewLineRequest requestNewLine = new NewLineRequest();
        requestNewLine.setTransactionId(MasMovilCounter.nextId());

        NewLineRequestLineInfo newLine = GetNewLineRequest.from.subscriber(cliente, abonado);

        controlPortabilidadOrdenUnica(customerId.get(), newLine.getPhoneNumber(), newLine.getIccid());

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

    private void threadSleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Optional<String> createLine(String idClienteMasMovil, NewLineRequest newLine) throws DataErrorException, RelaunchMessageException {
        try {
            cuentaApi.getApiClient().setApiKey(authenticationService.login());
            cuentaApi.addOrderItem(newLine, idClienteMasMovil);

            String orderId;
            int intentos = 1;

            // MÁSMÓVIL tarda un poco de tiempo en tener disponible la orden para obtener el ID
            do {
                threadSleep(10000l * intentos);

                orderId = searchOrderId(idClienteMasMovil, newLine.getTransactionId());

                intentos++;
            } while (StringUtils.isBlank(orderId) && intentos <= 5);

            if (StringUtils.isBlank(orderId)) {
                throw new DataErrorException("Orden ID no encontrada para transacción ID " + newLine.getTransactionId());
            } else {
                return Optional.of(orderId);
            }
        } catch (ApiException apiEx) {
            if (apiEx.getCode() == HTTP_STATUS_CODE_400 && UtilsEnum.instance.stringContainsAll(apiEx.getResponseBody(), true, "fallo",
                    "comunicación", "servidor", "vuelve", "intentarlo")) { // Mensaje original "Fallo de comunicación con el servidor. Vuelve a
                                                                           // intentarlo más tarde."
                throw new RelaunchMessageException("Fallo de comunicación interno de MásMóvil.", CREATE_LINE_RELANZAR_MENSAJE_MINUTOS);
            } else {
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
            }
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

    private String searchOrderId(String idClienteMasMovil, String transactionId) throws DataErrorException {
        try {
            cuentaApi.getApiClient().setApiKey(authenticationService.login());
            OrdersResponse ordersResponse = cuentaApi.getOrderHierarchy(idClienteMasMovil, new BigDecimal(DEFAULT_ROWS_PER_PAGE),
                    new BigDecimal(DEFAULT_ACTUAL_PAGE), null, null, null);

            if (ordersResponse != null && ordersResponse.getRows() != null && !ordersResponse.getRows().isEmpty()) {
                for (OrderListRows orderListRows : ordersResponse.getRows()) {
                    if (orderListRows.getTransactionId() != null && orderListRows.getTransactionId().equals(transactionId)) {
                        return orderListRows.getId();
                    }
                }
            }

        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }

        return null;
    }

    private void controlPortabilidadOrdenUnica(String idClienteMasMovil, String phone, String iccid)
            throws DataErrorException, RelaunchMessageException, DataRuleException {
        try {
            cuentaApi.getApiClient().setApiKey(authenticationService.login());
            OrdersResponse ordersResponse = cuentaApi.getOrderHierarchy(idClienteMasMovil, new BigDecimal(DEFAULT_ROWS_PER_PAGE),
                    new BigDecimal(DEFAULT_ACTUAL_PAGE), null, null, null);

            if (ordersResponse != null && ordersResponse.getRows() != null && !ordersResponse.getRows().isEmpty()) {

                for (OrderListRows orderListRows : ordersResponse.getRows()) {

                    if (StringUtils.equals(orderListRows.getPhone(), phone)
                            || (orderListRows.getSimAttributes() != null && StringUtils.equals(orderListRows.getSimAttributes().getICCID(), iccid))) {

                        Optional<InlineResponse200> inlineResponse = statusLineOrderId(orderListRows.getId());

                        if (inlineResponse.isPresent()) {
                            if (inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.ERROR)) {
                                orderApi.cancelOI(inlineResponse.get().getOrderDetail().getId(), "Decision operador", "Equivocacion");

                                throw new RelaunchMessageException("Solicitada cancelación orden: " + inlineResponse.get().getOrderDetail().getId(),
                                        CONTROL_PORTABILIDAD_ORDEN_UNICA_RELANZAR_MENSAJE_MINUTOS);
                            } else if (inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.ESPERANDO_PARA_CANCELAR)
                                    || inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.CANCELANDO)) {
                                throw new RelaunchMessageException("Esperando cancelación orden: " + inlineResponse.get().getOrderDetail().getId(),
                                        CONTROL_PORTABILIDAD_ORDEN_UNICA_RELANZAR_MENSAJE_MINUTOS);
                            } else if (inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.PENDIENTE)
                                    || inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.ESPERANDO_PARA_ENVIAR)
                                    || inlineResponse.get().getOrderDetail().getStatus().equals(StatusEnum.ENVIADA)) {
                                throw new DataRuleException("Existe una orden en curso: " + inlineResponse.get().getOrderDetail().getId());
                            }
                        }
                    }
                }
            }
        } catch (ApiException apiEx) {
            if (apiEx.getCode() != HTTP_STATUS_CODE_404)
                throw new DataErrorException(extractMessageAPIError(apiEx), apiEx);
        }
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
