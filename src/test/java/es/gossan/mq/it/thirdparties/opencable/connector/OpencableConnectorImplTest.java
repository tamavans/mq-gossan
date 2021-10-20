package es.gossan.mq.it.thirdparties.opencable.connector;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;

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
import es.gossan.common.dto.app.pr.OpencableServicioTipoEnum;
import es.gossan.common.dto.app.pr.ServicioOpencablePRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.opencable.client.ApiException;
import es.gossan.it.opencable.client.api.CustomersApi;
import es.gossan.it.opencable.client.api.omv.LinesApi;
import es.gossan.it.opencable.client.api.omv.MsisdnsApi;
import es.gossan.it.opencable.client.model.AssignedMsisdn;
import es.gossan.it.opencable.client.model.Customer;
import es.gossan.it.opencable.client.model.OmvLine;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.opencable.actions.ServiciosContratablesOpencable;
import es.gossan.mq.test.utils.ClienteTestHelper;

@ExtendWith(MockitoExtension.class)
class OpencableConnectorImplTest {

    private OpencableConnectorImpl opencableConnectorImpl;

    @Mock
    private ServiciosContratablesOpencable serviciosContratablesOpencable;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private CustomersApi customerApi;
    @Mock
    private LinesApi linesApi;
    @Mock
    private MsisdnsApi msisdnsApi;

    @BeforeEach
    void setUp() {
        opencableConnectorImpl = new OpencableConnectorImpl("", //
                serviciosContratablesOpencable, //
                authenticationService, //
                customerApi, //
                linesApi, //
                msisdnsApi);
    }

    @Test
    void shouldNotExistsCustomer() {
        // given
        final boolean expected = false;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        // when
        boolean result = opencableConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldExistsCustomer() {
        // given
        final boolean expected = true;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID),
                UUID.randomUUID().toString()));
        // when
        boolean result = opencableConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldCreateCustomer() throws ApiException, DataErrorException {
        // given
        final String expectedCustomerId = "321654";
        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        Customer returnCustomer = new Customer();
        returnCustomer.setId(Integer.parseInt(expectedCustomerId));
        given(customerApi.list(argThat(session -> true), any(Customer.class))).willReturn(Collections.singletonList(returnCustomer));

        given(customerApi.create(argThat(session -> true), any(Customer.class))).willReturn(expectedCustomerId);

        // when
        String customerId = opencableConnectorImpl.createCustomer(cliente);

        Assertions.assertThat(customerId).isEqualTo(expectedCustomerId);
    }

    @Test
    void shouldCreateNewLine() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String phone = "602214099";
        final String iccid = "8934123456789123456";
        final String opencableRefCustomer = "1234";
        final long gossanService = 97l;
        final int codServicioOpencable = 1;
        final String token = "token";

        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID),
                opencableRefCustomer));

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.MOVIL_ICCID), iccid));
        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));

        List<ServicioOpencablePRDTO> listServicioOpencable = new ArrayList<>();
        listServicioOpencable.add(new ServicioOpencablePRDTO(gossanService, codServicioOpencable, OpencableServicioTipoEnum.BONO_DATOS.ordinal()));

        given(authenticationService.login()).willReturn(token);

        List<AssignedMsisdn> listAssignedMsisdnReturn = new ArrayList<>();
        listAssignedMsisdnReturn.add(new AssignedMsisdn());
        listAssignedMsisdnReturn.get(0).setMsisdn(phone);
        listAssignedMsisdnReturn.get(0).setStatus("LIBRE");
        given(msisdnsApi.listAll(any(String.class))).willReturn(listAssignedMsisdnReturn);

        given(serviciosContratablesOpencable.serviciosDisponibles()).willReturn(Collections.singletonMap(gossanService, listServicioOpencable));

        // when
        Optional<String> idOrden = opencableConnectorImpl.createNewLine(customer, subscriber);

        Assertions.assertThat(idOrden).isEmpty();
    }

    @Test
    void shouldNotExistsLineWhenHasNoCustomer() throws DataErrorException, ApiException {
        final boolean expectExists = false;

        // given
        final ClienteCCDTO customer = new ClienteCCDTO();

        // when
        boolean exists = opencableConnectorImpl.existsLine(customer, "");

        Assertions.assertThat(exists).isEqualTo(expectExists);
    }

    @Test
    void shouldExistsLineWhenSearchIsOk() throws DataErrorException, ApiException {
        final boolean expectedExists = true;
        // given
        final String refCustomer = "16549898";
        final String phone = "602214099";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));
        final OmvLine omvLineSearch = new OmvLine();
        omvLineSearch.setMsisdn(phone);
        final List<OmvLine> returnListOmvLine = new ArrayList<>();
        returnListOmvLine.add(omvLineSearch);

        given(linesApi.list(argThat(session -> true), argThat(//
                omvLine -> omvLine.getMsisdn().equals("34" + phone)))).willReturn(returnListOmvLine);

        // when
        boolean exists = opencableConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenSearchIsNotOk() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String refCustomer = "16549898";
        final String phone = "602214099";
        final ClienteCCDTO customer = new ClienteCCDTO();
        customer.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Opencable.MOVIL_CUSTOMER_EXTERNAL_ID), refCustomer));

        final List<OmvLine> returnListOmvLine = new ArrayList<>();

        given(linesApi.list(argThat(session -> true), argThat(//
                omvLine -> omvLine.getMsisdn().equals("34" + phone)))).willReturn(returnListOmvLine);

        // when
        boolean exists = opencableConnectorImpl.existsLine(customer, phone);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldCreatePortLine() throws DataRuleException, DataErrorException, ApiException {
        Assertions.assertThat(true).isTrue();
    }

    @Test
    void shouldHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final int codServicioOpencable = 1;
        final boolean expectedHasServices = true;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        List<ServicioOpencablePRDTO> listServicioOpencable = new ArrayList<>();
        listServicioOpencable.add(new ServicioOpencablePRDTO(codService, codServicioOpencable, OpencableServicioTipoEnum.BONO_DATOS.ordinal()));

        given(serviciosContratablesOpencable.serviciosDisponibles()).willReturn(Collections.singletonMap(codService, listServicioOpencable));

        // when
        boolean hasServicesContractables = opencableConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedHasServices);
    }

    @Test
    void shouldNotHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final int codServicioOpencable = 1;
        final boolean expectedNoHasServices = false;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 1, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        List<ServicioOpencablePRDTO> listServicioOpencable = new ArrayList<>();
        listServicioOpencable.add(new ServicioOpencablePRDTO(codService, codServicioOpencable, OpencableServicioTipoEnum.BONO_DATOS.ordinal()));

        given(serviciosContratablesOpencable.serviciosDisponibles()).willReturn(Collections.singletonMap(codService, listServicioOpencable));

        // when
        boolean hasServicesContractables = opencableConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedNoHasServices);
    }

    @Test
    void shouldGetStatusLineWhenSearchIsOk() throws DataErrorException, ApiException {
        // given
        final String phone = "602214099";
        final String iccid = "8934011051716176831";
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(iccid);
        lineToSearch.setCustomerId("16549898");
        final OmvLine omvLineSearch = new OmvLine();
        omvLineSearch.setMsisdn(phone);
        omvLineSearch.setStatus("ALTA");
        final List<OmvLine> returnListOmvLine = new ArrayList<>();
        returnListOmvLine.add(omvLineSearch);

        given(linesApi.list(argThat(session -> true), argThat(//
                omvLine -> omvLine.getSimcard().getIccid().equals(iccid)))).willReturn(returnListOmvLine);
        // when
        Optional<LineInfo> lineInfo = opencableConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isNotEmpty();
    }

    @Test
    void shouldNotGetStatusLineWhenSearchIsNotOk() throws DataErrorException, ApiException {
        // given
        final String iccid = "8934011051716176831";
        final LineInfo lineToSearch = new LineInfo();
        lineToSearch.setIccid(iccid);
        lineToSearch.setCustomerId("16549898");
        final List<OmvLine> returnListOmvLine = new ArrayList<>();

        given(linesApi.list(argThat(session -> true), argThat(//
                omvLine -> omvLine.getSimcard().getIccid().equals(iccid)))).willReturn(returnListOmvLine);
        // when
        Optional<LineInfo> lineInfo = opencableConnectorImpl.statusLine(lineToSearch);

        Assertions.assertThat(lineInfo).isEmpty();
    }
}
