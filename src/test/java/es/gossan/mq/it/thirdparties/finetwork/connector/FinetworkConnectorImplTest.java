package es.gossan.mq.it.thirdparties.finetwork.connector;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.pr.ServicioFinetworkPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.finetwork.client.ApiException;
import es.gossan.it.finetwork.client.api.CustomerApi;
import es.gossan.it.finetwork.client.api.PhonelinesApi;
import es.gossan.it.finetwork.client.api.ServicesApi;
import es.gossan.it.finetwork.client.model.CustomersCreateRequest;
import es.gossan.it.finetwork.client.model.CustomersCreateResponse;
import es.gossan.it.finetwork.client.model.Phoneline;
import es.gossan.it.finetwork.client.model.PhonelineSearchByMsisdnResponse;
import es.gossan.it.finetwork.client.model.PhonelineStatus;
import es.gossan.it.finetwork.client.model.ServicesFileUploadResponse;
import es.gossan.it.finetwork.client.model.ServicesNewlineRequest;
import es.gossan.it.finetwork.client.model.ServicesPortabilityRequest;
import es.gossan.it.finetwork.client.model.ServicesPortabilityResponse;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.finetwork.actions.ServiciosContratablesFinetwork;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.test.utils.ClienteTestHelper;

@ExtendWith(MockitoExtension.class)
class FinetworkConnectorImplTest {

    FinetworkConnectorImpl finetworkConnectorImpl;

    @Mock
    GestionDocumentalCCService gestionDocumentalCCService;
    @Mock
    ServiciosContratablesFinetwork serviciosContratablesFinetwork;
    @Mock
    AuthenticationService authenticationService;
    @Mock
    CustomerApi customerApi;
    @Mock
    PhonelinesApi phonelinesApi;
    @Mock
    ServicesApi servicesApi;

    @BeforeEach
    void setUp() {
        finetworkConnectorImpl = new FinetworkConnectorImpl(0, //
                "", //
                serviciosContratablesFinetwork, //
                authenticationService, //
                customerApi, //
                phonelinesApi, //
                servicesApi, //
                gestionDocumentalCCService);
    }

    @Test
    void shouldNotExistsCustomer() {
        // given
        final boolean expected = false;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        // when
        boolean result = finetworkConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldExistsCustomer() {
        // given
        final boolean expected = true;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID),
                UUID.randomUUID().toString()));
        // when
        boolean result = finetworkConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldCreateCustomer() throws ApiException, DataErrorException {
        // given
        final String expectedCustomerId = "321654";
        final ClienteCCDTO customer = ClienteTestHelper.build.createValid();
        CustomersCreateResponse customersCreateResponse = new CustomersCreateResponse();
        customersCreateResponse.setId(Integer.parseInt(expectedCustomerId));

        given(customerApi.apiV1CustomersPost(any(CustomersCreateRequest.class), argThat(session -> true))).willReturn(customersCreateResponse);

        // when
        String customerId = finetworkConnectorImpl.createCustomer(customer);

        Assertions.assertThat(customerId).isEqualTo(expectedCustomerId);
    }

    @Test
    void shouldNotCreateNewLineMissingFile() throws DataRuleException, DataErrorException, ApiException {
        final ClienteCCDTO customer = new ClienteCCDTO();
        final AbonadosCCDTO subscriber = new AbonadosCCDTO(1l);
        subscriber.setAtributos(
                Collections.singletonList(new AbonadoAtributoCCDTO(1l, Constantes.Atributos.Telefonia.MOVIL_ICCID, UUID.randomUUID().toString())));

        // given
        given(gestionDocumentalCCService.find(argThat(dto -> true))).willReturn(Collections.emptyList());

        // when
        Throwable error = Assertions.catchThrowable(() -> finetworkConnectorImpl.createNewLine(customer, subscriber));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Falta documento FINETWORK");
    }

    @Test
    void shouldNotCreateNewLineMoreThanOneFile() throws DataRuleException, DataErrorException, ApiException {
        final ClienteCCDTO customer = new ClienteCCDTO();
        final AbonadosCCDTO subscriber = new AbonadosCCDTO(1l);

        // given
        final List<GestionDocumentalCCDTO> returnGestionDocumentalFind = new ArrayList<>();
        returnGestionDocumentalFind.add(new GestionDocumentalCCDTO(1l));
        returnGestionDocumentalFind.add(new GestionDocumentalCCDTO(2l));
        subscriber.setAtributos(
                Collections.singletonList(new AbonadoAtributoCCDTO(1l, Constantes.Atributos.Telefonia.MOVIL_ICCID, UUID.randomUUID().toString())));

        given(gestionDocumentalCCService.find(argThat(dto -> true))).willReturn(returnGestionDocumentalFind);

        // when
        Throwable error = Assertions.catchThrowable(() -> finetworkConnectorImpl.createNewLine(customer, subscriber));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Existe más de un documento FINETWORK para el abonado");
    }

    @Test
    void shouldCreateNewLine() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String iccid = "8934123456789123456";
        final String finetworkRefCustomer = "1234";
        final long gossanService = 97l;
        final int codServicioFinetwork = 1;

        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID),
                finetworkRefCustomer));

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setTxtTerminal("Nueva línea");
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID), iccid));
        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));

        given(serviciosContratablesFinetwork.serviciosDisponibles())
                .willReturn(Collections.singletonMap(gossanService, new ServicioFinetworkPRDTO(gossanService, codServicioFinetwork)));

        given(gestionDocumentalCCService.find(any(GestionDocumentalCCDTO.class)))
                .willReturn(Collections.singletonList(new GestionDocumentalCCDTO(1l)));

        given(gestionDocumentalCCService.file(new GestionDocumentalCCDTO(1l)))
                .willReturn(new StreamDTO(new byte[] { 0x00, 0x01, 0x02, 0x03 }, "FileName"));

        ServicesFileUploadResponse servicesFileUploadResponse = new ServicesFileUploadResponse();
        servicesFileUploadResponse.setId(1);

        given(servicesApi.apiV1ServicesUploadPost(any(File.class), argThat(session -> true))).willReturn(servicesFileUploadResponse);

        Phoneline phonelineResponse = new Phoneline();
        phonelineResponse.setId(1);

        given(servicesApi.apiV1ServicesNewlinePost(any(ServicesNewlineRequest.class), argThat(session -> true))).willReturn(phonelineResponse);

        // when
        Optional<String> idOrden = finetworkConnectorImpl.createNewLine(customer, subscriber);

        Assertions.assertThat(idOrden).isNotEmpty();
    }

    @Test
    void shouldNotExistsLineWhenHasNoCustomer() throws DataErrorException, ApiException {
        final boolean expectExists = false;

        // given
        final ClienteCCDTO customer = new ClienteCCDTO();

        // when
        boolean exists = finetworkConnectorImpl.existsLine(customer, "");

        Assertions.assertThat(exists).isEqualTo(expectExists);
    }

    @Test
    void shouldExistsLineWhenSearchIsOk() throws DataErrorException, ApiException {
        final boolean expectedExists = true;
        // given
        final String refCustomer = "3216549898";
        final String phone = "602214099";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        given(phonelinesApi.apiV1PhonelineSearchByMsisdnGet(argThat(session -> true), argThat(msisdn -> msisdn.equals(phone))))
                .willReturn(new PhonelineSearchByMsisdnResponse());

        // when
        boolean exists = finetworkConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenSearchIsNotOk() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String refCustomer = "3216549898";
        final String phone = "602214099";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        given(phonelinesApi.apiV1PhonelineSearchByMsisdnGet(argThat(session -> true), argThat(msisdn -> msisdn.equals(phone))))
                .willThrow(new ApiException(404, ""));

        // when
        boolean exists = finetworkConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldCreatePortLine() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String phone = "602214099";
        final String iccidDonante = "8934987654321987654";
        final String iccid = "8934123456789123456";
        final String finetworkRefCustomer = "1234";
        final String operadorDonante = "223";
        final long codService = 97l;
        final int codServicioFinetwork = 1;

        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.setTxtNombre("Test");
        customer.setTxtApellido("Apellidos");
        customer.setTxtIndfiscal("12345678z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), "CIF"));
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Finetwork.MOVIL_CUSTOMER_EXTERNAL_ID),
                finetworkRefCustomer));

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setTxtTerminal(phone);
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID_DONANTE), iccidDonante));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID), iccid));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_PREPAGO), "N"));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_FEC_PORTABILIDAD), "01/01/2020"));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_OTRO_TITULAR), "N"));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_OPERADOR_DONANTE), operadorDonante));

        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, codService, 1l)));

        given(gestionDocumentalCCService.find(any(GestionDocumentalCCDTO.class)))
                .willReturn(Collections.singletonList(new GestionDocumentalCCDTO(1l)));

        given(gestionDocumentalCCService.file(new GestionDocumentalCCDTO(1l)))
                .willReturn(new StreamDTO(new byte[] { 0x00, 0x01, 0x02, 0x03 }, "FileName"));

        ServicesFileUploadResponse servicesFileUploadResponse = new ServicesFileUploadResponse();
        servicesFileUploadResponse.setId(1);

        given(servicesApi.apiV1ServicesUploadPost(any(File.class), argThat(session -> true))).willReturn(servicesFileUploadResponse);

        given(serviciosContratablesFinetwork.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, new ServicioFinetworkPRDTO(codService, codServicioFinetwork)));

        ServicesPortabilityResponse servicesPortabilityResponse = new ServicesPortabilityResponse();
        servicesPortabilityResponse.setPhoneline(new Phoneline());
        servicesPortabilityResponse.getPhoneline().setId(1);

        given(servicesApi.apiV1ServicesPortabilityPost(any(ServicesPortabilityRequest.class), argThat(session -> true)))
                .willReturn(servicesPortabilityResponse);

        // when
        Optional<String> idOrden = finetworkConnectorImpl.createPortLine(customer, subscriber);

        Assertions.assertThat(idOrden).isNotEmpty();
    }

    @Test
    void shouldHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final int codServicioFinetwork = 1;
        final boolean expectedHasServices = true;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesFinetwork.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, new ServicioFinetworkPRDTO(codService, codServicioFinetwork)));

        // when
        boolean hasServicesContractables = finetworkConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedHasServices);
    }

    @Test
    void shouldNotHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final int codServicioFinetwork = 1;
        final boolean expectedNoHasServices = false;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 1, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesFinetwork.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, new ServicioFinetworkPRDTO(codService, codServicioFinetwork)));

        // when
        boolean hasServicesContractables = finetworkConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedNoHasServices);
    }

    private void statusLine(String currentStatusName, LineInfo.Status status) throws DataErrorException, ApiException {
        // given
        final String phone = "602214099";
        final String customerIdValor = "6022";
        final String lineInfoIdValor = "3456";

        final LineInfo lineInfoSearch = new LineInfo();
        lineInfoSearch.setId(lineInfoIdValor);
        lineInfoSearch.setCustomerId(customerIdValor);

        List<Phoneline> listPhonelineResponse = new ArrayList<>();
        Phoneline phoneline = new Phoneline();
        phoneline.setId(Integer.parseInt(lineInfoIdValor));
        phoneline.setMsisdn(phone);
        phoneline.setCurrentStatus(new PhonelineStatus());
        phoneline.getCurrentStatus().setName(currentStatusName);
        listPhonelineResponse.add(phoneline);

        given(customerApi.apiV1CustomersCustomerIdServicesGet(argThat(authorization -> true),
                argThat(customerId -> customerId.equals(customerIdValor)))).willReturn(listPhonelineResponse);

        LineInfo lineInfoExpected = new LineInfo();
        lineInfoExpected.setId(lineInfoIdValor);
        lineInfoExpected.setCustomerId(customerIdValor);
        lineInfoExpected.setPhone(phone);
        lineInfoExpected.setStatus(status);

        // when
        Optional<LineInfo> lineInfo = finetworkConnectorImpl.statusLine(lineInfoSearch);

        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(lineInfoExpected.getId());
        Assertions.assertThat(lineInfo.get().getCustomerId()).isEqualTo(lineInfoExpected.getCustomerId());
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(lineInfoExpected.getPhone());
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(lineInfoExpected.getStatus());
    }

    @Test
    void shouldStatusLineACTIVEWhenStatusACTIVADO() throws DataErrorException, ApiException {
        this.statusLine("ACTIVADO", LineInfo.Status.ACTIVE);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusPORTABILIDAD_CANCELADA() throws DataErrorException, ApiException {
        this.statusLine("PORTABILIDAD CANCELADA", LineInfo.Status.REJECTED);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusPORTABILIDAD_RECHAZADA() throws DataErrorException, ApiException {
        this.statusLine("PORTABILIDAD RECHAZADA", LineInfo.Status.REJECTED);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusPORTABILIDAD_ERROR() throws DataErrorException, ApiException {
        this.statusLine("PORTABILIDAD ERROR", LineInfo.Status.REJECTED);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusCANCELADO() throws DataErrorException, ApiException {
        this.statusLine("CANCELADO", LineInfo.Status.REJECTED);
    }

    @Test
    void shouldStatusLineLOWWhenStatusBAJA() throws DataErrorException, ApiException {
        this.statusLine("BAJA", LineInfo.Status.LOW);
    }

    @Test
    void shouldStatusLineIN_PROGRESStatusOther() throws DataErrorException, ApiException {
        // given
        final String customerIdValor = "6022";
        final String lineInfoIdValor = "3456";

        final LineInfo lineInfoSearch = new LineInfo();
        lineInfoSearch.setId(lineInfoIdValor);
        lineInfoSearch.setCustomerId(customerIdValor);

        List<Phoneline> listPhonelineResponse = new ArrayList<>();
        Phoneline phoneline = new Phoneline();
        phoneline.setId(Integer.parseInt(lineInfoIdValor));
        phoneline.setCurrentStatus(new PhonelineStatus());
        phoneline.getCurrentStatus().setName("SUSPENDIDO");
        listPhonelineResponse.add(phoneline);

        given(customerApi.apiV1CustomersCustomerIdServicesGet(argThat(authorization -> true),
                argThat(customerId -> customerId.equals(customerIdValor)))).willReturn(listPhonelineResponse);

        LineInfo lineInfoExpected = new LineInfo();
        lineInfoExpected.setId(lineInfoIdValor);
        lineInfoExpected.setCustomerId(customerIdValor);
        lineInfoExpected.setStatus(LineInfo.Status.IN_PROGRESS);

        // when
        Optional<LineInfo> lineInfo = finetworkConnectorImpl.statusLine(lineInfoSearch);

        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(lineInfoExpected.getId());
        Assertions.assertThat(lineInfo.get().getCustomerId()).isEqualTo(lineInfoExpected.getCustomerId());
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(lineInfoExpected.getStatus());
    }

    @Test
    void shouldStatusLineIN_PROGRESSWhenLineInfoIdNoExits() throws DataErrorException, ApiException {
        // given
        final String customerIdValor = "6022";
        final String lineInfoIdValor = "3456";

        final LineInfo lineInfoSearch = new LineInfo();
        lineInfoSearch.setId(lineInfoIdValor);
        lineInfoSearch.setCustomerId(customerIdValor);

        List<Phoneline> listPhonelineResponse = new ArrayList<>();

        given(customerApi.apiV1CustomersCustomerIdServicesGet(argThat(authorization -> true),
                argThat(customerId -> customerId.equals(customerIdValor)))).willReturn(listPhonelineResponse);

        LineInfo lineInfoExpected = new LineInfo();
        lineInfoExpected.setId(lineInfoIdValor);
        lineInfoExpected.setCustomerId(customerIdValor);
        lineInfoExpected.setStatus(LineInfo.Status.IN_PROGRESS);

        // when
        Optional<LineInfo> lineInfo = finetworkConnectorImpl.statusLine(lineInfoSearch);

        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(lineInfoExpected.getId());
        Assertions.assertThat(lineInfo.get().getCustomerId()).isEqualTo(lineInfoExpected.getCustomerId());
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(lineInfoExpected.getStatus());
    }
}
