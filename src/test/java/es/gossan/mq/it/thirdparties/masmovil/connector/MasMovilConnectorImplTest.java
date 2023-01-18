package es.gossan.mq.it.thirdparties.masmovil.connector;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.only;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.StringUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.pr.ServicioMasMovilPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.masmovil.client.ApiException;
import es.gossan.it.masmovil.client.api.ActivoApi;
import es.gossan.it.masmovil.client.api.CuentaApi;
import es.gossan.it.masmovil.client.api.OrdenApi;
import es.gossan.it.masmovil.client.model.AccountRequest;
import es.gossan.it.masmovil.client.model.AssetListRows;
import es.gossan.it.masmovil.client.model.AssetsResponse;
import es.gossan.it.masmovil.client.model.InlineResponse200;
import es.gossan.it.masmovil.client.model.OrderListRows;
import es.gossan.it.masmovil.client.model.OrdersResponse;
import es.gossan.it.masmovil.client.model.SimAttributes;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.exception.RelaunchMessageException;
import es.gossan.mq.it.thirdparties.masmovil.actions.ServiciosContratablesMasMovil;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.test.utils.ClienteTestHelper;

@ExtendWith(MockitoExtension.class)
class MasMovilConnectorImplTest {

    private MasMovilConnectorImpl masMovilConnectorImpl;

    @Mock
    private ServiciosContratablesMasMovil serviciosContratablesMasMovil;

    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private CuentaApi accountService;
    @Mock
    private ActivoApi assetsService;
    @Mock
    private OrdenApi orderService;

    @BeforeEach
    public void setUp() {
        masMovilConnectorImpl = new MasMovilConnectorImpl("", serviciosContratablesMasMovil, authenticationService, accountService, assetsService,
                orderService);
    }

    @Test
    void shouldNotExistsCustomer() {
        // given
        final boolean expected = false;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        // when
        boolean result = masMovilConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldExistsCustomer() {
        // given
        final boolean expected = true;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID),
                UUID.randomUUID().toString()));
        // when
        boolean result = masMovilConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldCreateCustomer() throws ApiException, DataErrorException {
        // given
        final String expectedCustomerId = "321654";
        final ClienteCCDTO customer = ClienteTestHelper.build.createValid();

        given(accountService.addAccount(any(AccountRequest.class))).willReturn(expectedCustomerId);
        // when
        String customerId = masMovilConnectorImpl.createCustomer(customer);

        Assertions.assertThat(customerId).isEqualTo(expectedCustomerId);
    }

    @Test
    void shouldCreateNewLine() throws DataRuleException, DataErrorException, ApiException, RelaunchMessageException {
        // given
        final String iccid = "908976422";
        final String masmovilRefCustomer = "98373KGLER";
        final long codService = 97l;
        final String tariffCode = UUID.randomUUID().toString();
        final String bonusCode = UUID.randomUUID().toString();
        final String promoCode = UUID.randomUUID().toString();

        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), masmovilRefCustomer));

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID), iccid));
        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, codService, 1l)));

        given(serviciosContratablesMasMovil.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, serviciosAContratarEnMasMovil(codService, tariffCode, bonusCode, promoCode)));

        // when
        Optional<String> idOrden = masMovilConnectorImpl.createNewLine(customer, subscriber);

        Assertions.assertThat(idOrden).isEmpty();

        verify(accountService, only()).addOrderItem(argThat(newLine -> !newLine.getLineInfo().isEmpty()//
                && newLine.getLineInfo().get(0).getIccid().equals(iccid)//
                && StringUtils.isNotBlank(newLine.getLineInfo().get(0).getIdLine()) //
                && newLine.getLineInfo().get(0).getProductInfo().getId().equals(tariffCode) //
                && newLine.getLineInfo().get(0).getProductInfo().getAdditionalBonds().get(0).getId().equals(bonusCode)//
                && newLine.getLineInfo().get(0).getProductInfo().getPromotions().get(0).getId().equals(promoCode)//
        ), argThat(id -> id.equals(masmovilRefCustomer)));

    }

    @Test
    void shouldNotExistsLineWhenHasNoCustomer() throws DataErrorException {
        final boolean expectExists = false;

        // given
        final ClienteCCDTO customer = new ClienteCCDTO();

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, "");

        Assertions.assertThat(exists).isEqualTo(expectExists);
    }

    @Test
    void shouldExistsLineWhenHasAssets() throws DataErrorException, ApiException {
        final boolean expectedExists = true;
        // given
        final String refCustomer = "3216549898";
        final String phone = "453645634";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final AssetsResponse phoneAssets = new AssetsResponse();
        phoneAssets.addRowsItem(new AssetListRows());

        given(assetsService.getAssetList(argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows),
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(msisdn -> msisdn.equals(phone)), argThat(initdate -> true), argThat(endDate -> true), argThat(status -> true)))
                        .willReturn(phoneAssets);

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldExistsLineWhenHasOrder() throws DataErrorException, ApiException {
        final boolean expectedExists = true;
        // given
        final String refCustomer = "3216549898";
        final String phone = "453645634";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final AssetsResponse emptyPhoneAssets = new AssetsResponse();
        emptyPhoneAssets.setRows(Collections.emptyList());

        given(assetsService.getAssetList(argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows),
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(msisdn -> msisdn.equals(phone)), argThat(initdate -> true), argThat(endDate -> true), argThat(status -> true)))
                        .willReturn(emptyPhoneAssets);

        final OrdersResponse ordersResponse = new OrdersResponse();
        final OrderListRows rowOrder = new OrderListRows();
        rowOrder.setStatus(OrderListRows.StatusEnum.ENVIADA);
        ordersResponse.addRowsItem(rowOrder);
        given(accountService.getOrderHierarchy(argThat(customerId -> customerId.equals(refCustomer)), argThat(row -> true), argThat(page -> true),
                argThat(msisdn -> msisdn.equals(phone)), argThat(initDate -> true), argThat(endDate -> true))).willReturn(ordersResponse);

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenNoAssetNoOrder() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String refCustomer = "3216549898";
        final String phone = "453645634";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final AssetsResponse emptyPhoneAssets = new AssetsResponse();
        emptyPhoneAssets.setRows(Collections.emptyList());

        given(assetsService.getAssetList(argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows),
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(msisdn -> msisdn.equals(phone)), argThat(initdate -> true), argThat(endDate -> true), argThat(status -> true)))
                        .willReturn(emptyPhoneAssets);

        final OrdersResponse ordersResponse = new OrdersResponse();
        ordersResponse.setRows(Collections.emptyList());
        given(accountService.getOrderHierarchy(argThat(customerId -> customerId.equals(refCustomer)), argThat(row -> true), argThat(page -> true),
                argThat(msisdn -> msisdn.equals(phone)), argThat(initDate -> true), argThat(endDate -> true))).willReturn(ordersResponse);

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenHasOrderCompleted() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String refCustomer = "3216549898";
        final String phone = "453645634";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final AssetsResponse emptyPhoneAssets = new AssetsResponse();
        emptyPhoneAssets.setRows(Collections.emptyList());

        given(assetsService.getAssetList(argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows),
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(msisdn -> msisdn.equals(phone)), argThat(initdate -> true), argThat(endDate -> true), argThat(status -> true)))
                        .willReturn(emptyPhoneAssets);

        final OrdersResponse ordersResponse = new OrdersResponse();
        final OrderListRows rowOrder = new OrderListRows();
        rowOrder.setStatus(OrderListRows.StatusEnum.COMPLETADA);
        ordersResponse.addRowsItem(rowOrder);
        given(accountService.getOrderHierarchy(argThat(customerId -> customerId.equals(refCustomer)), argThat(row -> true), argThat(page -> true),
                argThat(msisdn -> msisdn.equals(phone)), argThat(initDate -> true), argThat(endDate -> true))).willReturn(ordersResponse);

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenHasOrderRejected() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String refCustomer = "3216549898";
        final String phone = "453645634";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final AssetsResponse emptyPhoneAssets = new AssetsResponse();
        emptyPhoneAssets.setRows(Collections.emptyList());

        given(assetsService.getAssetList(argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows),
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(msisdn -> msisdn.equals(phone)), argThat(initdate -> true), argThat(endDate -> true), argThat(status -> true)))
                        .willReturn(emptyPhoneAssets);

        final OrdersResponse ordersResponse = new OrdersResponse();
        final OrderListRows rowOrder = new OrderListRows();
        rowOrder.setStatus(OrderListRows.StatusEnum.CANCELADA);
        ordersResponse.addRowsItem(rowOrder);
        given(accountService.getOrderHierarchy(argThat(customerId -> customerId.equals(refCustomer)), argThat(row -> true), argThat(page -> true),
                argThat(msisdn -> msisdn.equals(phone)), argThat(initDate -> true), argThat(endDate -> true))).willReturn(ordersResponse);

        // when
        boolean exists = masMovilConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldCreatePortLine() throws DataRuleException, DataErrorException, ApiException, RelaunchMessageException {
        // given
        final String iccid = "908976422";
        final String masmovilRefCustomer = "98373KGLER";
        final long codService = 97l;
        final String tariffCode = UUID.randomUUID().toString();
        final String bonusCode = UUID.randomUUID().toString();
        final String promoCode = UUID.randomUUID().toString();

        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.setTxtNombre("Test");
        customer.setTxtApellido("Apellidos");
        customer.setTxtIndfiscal("12345678z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), "CIF"));
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Masmovil.MOVIL_CUSTOMER_EXTERNAL_ID), masmovilRefCustomer));

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID), iccid));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PREPAGO), "N"));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD), "01/01/2020"));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR), "N"));
        subscriber.addAttribute(
                new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE), "Telefonica Movistar"));

        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, codService, 1l)));

        given(serviciosContratablesMasMovil.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, serviciosAContratarEnMasMovil(codService, tariffCode, bonusCode, promoCode)));

        // when
        Optional<String> idOrden = masMovilConnectorImpl.createPortLine(customer, subscriber);

        Assertions.assertThat(idOrden).isEmpty();

        verify(accountService, only()).addOrderItem(argThat(newLine -> !newLine.getLineInfo().isEmpty()//
                && newLine.getLineInfo().get(0).getIccid().equals(iccid)//
                && StringUtils.isNotBlank(newLine.getLineInfo().get(0).getIdLine()) //
                && newLine.getLineInfo().get(0).getProductInfo().getId().equals(tariffCode) //
                && newLine.getLineInfo().get(0).getProductInfo().getAdditionalBonds().get(0).getId().equals(bonusCode)//
                && newLine.getLineInfo().get(0).getProductInfo().getPromotions().get(0).getId().equals(promoCode)//
        ), argThat(id -> id.equals(masmovilRefCustomer)));
    }

    @Test
    void shouldHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final String tariffCode = UUID.randomUUID().toString();
        final String bonusCode = UUID.randomUUID().toString();
        final String promoCode = UUID.randomUUID().toString();
        final boolean expectedHasServices = true;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesMasMovil.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, serviciosAContratarEnMasMovil(codService, tariffCode, bonusCode, promoCode)));

        // when
        boolean hasServicesContractables = masMovilConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedHasServices);
    }

    @Test
    void shouldNotHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final String tariffCode = UUID.randomUUID().toString();
        final String bonusCode = UUID.randomUUID().toString();
        final String promoCode = UUID.randomUUID().toString();
        final boolean expectedNoHasServices = false;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 1, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesMasMovil.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, serviciosAContratarEnMasMovil(codService, tariffCode, bonusCode, promoCode)));

        // when
        boolean hasServicesContractables = masMovilConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedNoHasServices);
    }

    @Test
    void shouldNotGetStatusLineWhenSearchByIdLOrderAndNotExist() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setId(UUID.randomUUID().toString());

        given(authenticationService.login()).willReturn(UUID.randomUUID().toString());
        given(orderService.getOIById(any(String.class))).willThrow(new ApiException(404, ""));
        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isEmpty();
    }

    @Test
    void shouldGetStatusLineWhenSearchByIdOrdenInProgress() throws DataErrorException, ApiException {
        // given
        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();

        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setId(expectedIdOrder);

        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.PENDIENTE);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final InlineResponse200 inlineResponse200 = new InlineResponse200();
        inlineResponse200.setOrderDetail(order);

        given(orderService.getOIById(argThat(id -> id.equals(expectedIdOrder)))).willReturn(inlineResponse200);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.IN_PROGRESS);

    }

    @Test
    void shouldGetStatusLineWhenSearchByIdOrdenActive() throws DataErrorException, ApiException {
        // given
        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();

        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setId(expectedIdOrder);

        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.COMPLETADA);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final InlineResponse200 inlineResponse200 = new InlineResponse200();
        inlineResponse200.setOrderDetail(order);

        given(orderService.getOIById(argThat(id -> id.equals(expectedIdOrder)))).willReturn(inlineResponse200);
        given(authenticationService.login()).willReturn(UUID.randomUUID().toString());

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.ACTIVE);
    }

    @Test
    void shouldGetStatusLineWhenSearchByIdOrdenCancel() throws DataErrorException, ApiException {
        // given
        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();

        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setId(expectedIdOrder);

        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.CANCELADA);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final InlineResponse200 inlineResponse200 = new InlineResponse200();
        inlineResponse200.setOrderDetail(order);

        given(orderService.getOIById(argThat(id -> id.equals(expectedIdOrder)))).willReturn(inlineResponse200);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.REJECTED);
    }

    @Test
    void shouldNotGetStatusLineWhenSearchByCustomerIccidAndNotExist() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final OrdersResponse emptyResponse = new OrdersResponse();
        emptyResponse.setRows(Collections.emptyList());
        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(emptyResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isEmpty();
        verify(accountService).getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null) //

        );
    }

    @Test
    void shouldGetStatusLineWhenSearchByCustomerIccidSingleResultActive() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();
        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.COMPLETADA);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final OrdersResponse singleResponse = new OrdersResponse();
        singleResponse.setRows(Collections.singletonList(order));

        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(singleResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.ACTIVE);

    }

    @Test
    void shouldGetStatusLineWhenSearchByCustomerIccidSingleResultRejected() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();
        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.CANCELADA);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final OrdersResponse singleResponse = new OrdersResponse();
        singleResponse.setRows(Collections.singletonList(order));

        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(singleResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.REJECTED);

    }

    @Test
    void shouldGetStatusLineWhenSearchByCustomerIccidSingleResultInProgress() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();
        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.PENDIENTE);
        order.setId(expectedIdOrder);
        order.setPhone(expectedPhone);

        final OrdersResponse singleResponse = new OrdersResponse();
        singleResponse.setRows(Collections.singletonList(order));

        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(singleResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.IN_PROGRESS);

    }

    @Test
    void shouldNOGetStatusLineWhenSearchByCustomerIccidWithOtherOrderInProgress() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final OrdersResponse singleOtherICCIDResponse = new OrdersResponse();
        singleOtherICCIDResponse.setRows(new ArrayList<>(3));

        final OrderListRows inprogressNoICCID = new OrderListRows();
        inprogressNoICCID.setAccountId(lineToSearch.getCustomerId());
        inprogressNoICCID.setSimAttributes(new SimAttributes());
        inprogressNoICCID.getSimAttributes().setICCID(UUID.randomUUID().toString());
        inprogressNoICCID.setStatus(OrderListRows.StatusEnum.ENVIADA);
        inprogressNoICCID.setId(UUID.randomUUID().toString());
        inprogressNoICCID.setPhone(UUID.randomUUID().toString());

        singleOtherICCIDResponse.getRows().add(inprogressNoICCID);

        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(singleOtherICCIDResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isEmpty();

    }

    @Test
    void shouldGetStatusLineWhenSearchByCustomerIccidMultipleResult() throws DataErrorException, ApiException {
        // given
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(UUID.randomUUID().toString());
        lineToSearch.setCustomerId(UUID.randomUUID().toString());
        lineToSearch.setDate(LocalDate.of(2020, 10, 1));

        final String expectedPhone = "069532145";
        final String expectedIdOrder = UUID.randomUUID().toString();

        final OrdersResponse multipleResponse = new OrdersResponse();
        multipleResponse.setRows(new ArrayList<>(3));

        final OrderListRows orderRejected = new OrderListRows();
        orderRejected.setAccountId(lineToSearch.getCustomerId());
        orderRejected.setSimAttributes(new SimAttributes());
        orderRejected.getSimAttributes().setICCID(lineToSearch.getIccid());
        orderRejected.setStatus(OrderListRows.StatusEnum.CANCELADA);
        orderRejected.setId(UUID.randomUUID().toString());
        orderRejected.setCreatedDate(MasMovilConnectorImpl.DATE_FORMAT.format(LocalDateTime.of(LocalDate.of(2020, 1, 1), LocalTime.now())));
        orderRejected.setPhone(expectedPhone);

        multipleResponse.getRows().add(orderRejected);

        final OrderListRows inprogressNoICCID = new OrderListRows();
        inprogressNoICCID.setAccountId(lineToSearch.getCustomerId());
        inprogressNoICCID.setSimAttributes(new SimAttributes());
        inprogressNoICCID.getSimAttributes().setICCID(UUID.randomUUID().toString());
        inprogressNoICCID.setStatus(OrderListRows.StatusEnum.ENVIADA);
        inprogressNoICCID.setId(UUID.randomUUID().toString());
        inprogressNoICCID.setPhone(UUID.randomUUID().toString());
        inprogressNoICCID.setCreatedDate(MasMovilConnectorImpl.DATE_FORMAT.format(LocalDateTime.of(LocalDate.of(2020, 10, 1), LocalTime.now())));

        multipleResponse.getRows().add(inprogressNoICCID);

        final OrderListRows order = new OrderListRows();
        order.setAccountId(lineToSearch.getCustomerId());
        order.setSimAttributes(new SimAttributes());
        order.getSimAttributes().setICCID(lineToSearch.getIccid());
        order.setStatus(OrderListRows.StatusEnum.ENVIADA);
        order.setId(expectedIdOrder);
        order.setCreatedDate(MasMovilConnectorImpl.DATE_FORMAT.format(LocalDateTime.of(LocalDate.of(2020, 9, 1), LocalTime.now())));
        order.setPhone(expectedPhone);

        multipleResponse.getRows().add(order);

        given(accountService.getOrderHierarchy(argThat(customer -> customer.equals(lineToSearch.getCustomerId())), //
                argThat(rows -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ROWS_PER_PAGE) == rows), //
                argThat(actualPage -> new BigDecimal(MasMovilConnectorImpl.DEFAULT_ACTUAL_PAGE) == actualPage), //
                argThat(phone -> phone == null), //
                argThat(initDate -> initDate.getYear() == lineToSearch.getDate().getYear()
                        && initDate.getDayOfMonth() == lineToSearch.getDate().getDayOfMonth()
                        && initDate.getMonthValue() == lineToSearch.getDate().getMonthValue()), //
                argThat(endDate -> endDate == null))).willReturn(multipleResponse);

        // when
        Optional<LineInfo> lineInfo = masMovilConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(expectedIdOrder);
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(expectedPhone);
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(LineInfo.Status.IN_PROGRESS);

    }

    private List<ServicioMasMovilPRDTO> serviciosAContratarEnMasMovil(Long gossanService, String tarif, String bonus, String promo) {
        List<ServicioMasMovilPRDTO> contractablesServices = new ArrayList<>(3);

        contractablesServices.add(new ServicioMasMovilPRDTO(gossanService, tarif, 1));
        contractablesServices.add(new ServicioMasMovilPRDTO(gossanService, promo, 2));
        contractablesServices.add(new ServicioMasMovilPRDTO(gossanService, bonus, 0));

        return contractablesServices;
    }
}
