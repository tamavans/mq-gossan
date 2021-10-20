package es.gossan.mq.it.thirdparties.ptv.fijo.connector;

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
import es.gossan.common.dto.app.cc.clientes.GestionDocumentalCCDTO;
import es.gossan.common.dto.app.pr.ServicioPTVFijoPRDTO;
import es.gossan.common.dto.core.StreamDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.telecom.ptv.fijo.client.ApiException;
import es.gossan.it.telecom.ptv.fijo.client.api.ContratosApi;
import es.gossan.it.telecom.ptv.fijo.client.api.DocumentacionApi;
import es.gossan.it.telecom.ptv.fijo.client.api.LineasApi;
import es.gossan.it.telecom.ptv.fijo.client.model.Auth;
import es.gossan.it.telecom.ptv.fijo.client.model.InfoLinea;
import es.gossan.it.telecom.ptv.fijo.client.model.RegistroContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.RegistroLinea;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestGetContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestPostDocumento;
import es.gossan.it.telecom.ptv.fijo.client.model.RequestSetUsuario;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseGetContrato;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponsePostDocumento;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseSetLineaFija;
import es.gossan.it.telecom.ptv.fijo.client.model.ResponseSetUsuario;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.LineInfo;
import es.gossan.mq.it.thirdparties.ptv.fijo.actions.ServiciosContratablesPTVFijo;
import es.gossan.mq.test.utils.ClienteTestHelper;

@ExtendWith(MockitoExtension.class)
class PTVFijoConnectorImplTest {

    PTVFijoConnectorImpl PTVFijoConnectorImpl;

    @Mock
    GestionDocumentalCCService gestionDocumentalCCService;
    @Mock
    ServiciosContratablesPTVFijo serviciosContratablesPTVFijo;
    @Mock
    PTVFijoAuthenticationService authenticationService;
    @Mock
    ContratosApi contratosApi;
    @Mock
    LineasApi lineasApi;
    @Mock
    DocumentacionApi documentacionApi;

    @BeforeEach
    void setUp() {
        PTVFijoConnectorImpl = new PTVFijoConnectorImpl("", //
                serviciosContratablesPTVFijo, //
                authenticationService, //
                gestionDocumentalCCService, //
                contratosApi, //
                lineasApi, //
                documentacionApi);
    }

    @Test
    void shouldNotExistsCustomer() throws DataErrorException {
        // given
        final boolean expected = false;
        final ClienteCCDTO customer = new ClienteCCDTO(-1l);
        // when
        boolean result = PTVFijoConnectorImpl.existsCustomerId(customer);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldExistsCustomer() throws DataErrorException {
        // given
        final boolean expected = true;
        final ClienteCCDTO cliente = new ClienteCCDTO(-1l);
        cliente.addAtribute(new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID),
                UUID.randomUUID().toString()));
        // when
        boolean result = PTVFijoConnectorImpl.existsCustomerId(cliente);

        Assertions.assertThat(result).isEqualTo(expected);
    }

    @Test
    void shouldCreateCustomer() throws ApiException, DataErrorException {
        // given
        final String expectedCodTercero = "11111";
        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        ResponseSetUsuario responseSetUsuario = new ResponseSetUsuario();
        responseSetUsuario.setCodTercero(expectedCodTercero);

        given(contratosApi.setUsuario(any(RequestSetUsuario.class), any(Auth.class))).willReturn(responseSetUsuario);

        // when
        String codTercero = PTVFijoConnectorImpl.createCustomer(cliente);

        Assertions.assertThat(codTercero).isEqualTo(expectedCodTercero);
    }

    @Test
    void shouldCreateNewLine() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String phoneNew = "959416430";
        final String customerExternalId = "1234";
        final String contratoOficial = "7896";
        final long gossanService = 97l;

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();
        cliente.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID), customerExternalId));

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CONTRATO_OFICIAL), contratoOficial));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(gestionDocumentalCCService.find(any(GestionDocumentalCCDTO.class)))
                .willReturn(Collections.singletonList(new GestionDocumentalCCDTO(1l)));

        given(gestionDocumentalCCService.file(new GestionDocumentalCCDTO(1l)))
                .willReturn(new StreamDTO(new byte[] { 0x00, 0x01, 0x02, 0x03 }, "FileName"));

        ResponsePostDocumento responsePostDocumento = new ResponsePostDocumento();
        responsePostDocumento.setStatus("OK");

        given(documentacionApi.postDocumento(any(RequestPostDocumento.class), any(Auth.class))).willReturn(responsePostDocumento);

        ResponseSetLineaFija responseSetLineaFija = new ResponseSetLineaFija();
        responseSetLineaFija.setRegistro(new RegistroLinea());
        responseSetLineaFija.getRegistro().setNumero(phoneNew);

        given(lineasApi.setLineaFija(argThat(requestSetLineaFija -> requestSetLineaFija.getCuarto().equals(customerExternalId) //
                && requestSetLineaFija.getContratoOficial().equals(contratoOficial)), any(Auth.class))).willReturn(responseSetLineaFija);

        // when
        Optional<String> idOrden = PTVFijoConnectorImpl.createNewLine(cliente, abonado);

        Assertions.assertThat(idOrden).isNotEmpty();
    }

    @Test
    void shouldExistsLineWhenSearchIsOk() throws DataErrorException, ApiException {
        final boolean expectedExists = true;
        // given
        final String customerExternalId = "3216549898";
        final String phoneSearch = "959416430";
        final ClienteCCDTO cliente = new ClienteCCDTO();
        cliente.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID), customerExternalId));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        ResponseGetContrato responseGetContrato = new ResponseGetContrato();
        responseGetContrato.setRegistro(new ArrayList<>());

        RegistroContrato registroContrato = new RegistroContrato();
        registroContrato.setContrato("1");
        registroContrato.setTercero("45");

        responseGetContrato.getRegistro().add(registroContrato);

        given(contratosApi.getContratos(any(RequestGetContrato.class), any(Auth.class))).willReturn(responseGetContrato);

        InfoLinea infoLinea = new InfoLinea();
        infoLinea.setTlfno(phoneSearch);

        given(lineasApi.getLineas(argThat(requestGetLineas -> requestGetLineas.getContrato().equals(registroContrato.getContrato())
                && requestGetLineas.getTercero().equals(registroContrato.getTercero())), any(Auth.class)))
                        .willReturn(Collections.singletonList(infoLinea));

        // when
        boolean exists = PTVFijoConnectorImpl.existsLine(cliente, phoneSearch);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldNotExistsLineWhenSearchIsNotOk() throws DataErrorException, ApiException {
        final boolean expectedExists = false;
        // given
        final String customerExteranalId = "3216549898";
        final String phoneSearch = "959416430";
        final ClienteCCDTO cliente = new ClienteCCDTO();
        cliente.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID), customerExteranalId));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        ResponseGetContrato responseGetContrato = new ResponseGetContrato();
        responseGetContrato.setRegistro(new ArrayList<>());

        RegistroContrato registroContrato = new RegistroContrato();
        registroContrato.setContrato("1");
        registroContrato.setTercero("45");

        responseGetContrato.getRegistro().add(registroContrato);

        given(contratosApi.getContratos(any(RequestGetContrato.class), any(Auth.class))).willReturn(responseGetContrato);

        InfoLinea infoLinea = new InfoLinea();
        infoLinea.setTlfno("959417075");

        given(lineasApi.getLineas(argThat(requestGetLineas -> requestGetLineas.getContrato().equals(registroContrato.getContrato())
                && requestGetLineas.getTercero().equals(registroContrato.getTercero())), any(Auth.class)))
                        .willReturn(Collections.singletonList(infoLinea));

        // when
        boolean exists = PTVFijoConnectorImpl.existsLine(cliente, phoneSearch);

        Assertions.assertThat(exists).isEqualTo(expectedExists);
    }

    @Test
    void shouldCreatePortLine() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String phonePort = "959416430";
        final String customerExternalId = "1234";
        final String contratoOficial = "7896";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();
        cliente.addAtribute(
                new ClienteAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CUSTOMER_EXTERNAL_ID), customerExternalId));

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setTxtTerminal(phonePort);
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Telefonia.Ptv.FIJO_CONTRATO_OFICIAL), contratoOficial));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(gestionDocumentalCCService.find(any(GestionDocumentalCCDTO.class)))
                .willReturn(Collections.singletonList(new GestionDocumentalCCDTO(1l)));

        given(gestionDocumentalCCService.file(new GestionDocumentalCCDTO(1l)))
                .willReturn(new StreamDTO(new byte[] { 0x00, 0x01, 0x02, 0x03 }, "FileName"));

        ResponsePostDocumento responsePostDocumento = new ResponsePostDocumento();
        responsePostDocumento.setStatus("OK");

        given(documentacionApi.postDocumento(any(RequestPostDocumento.class), any(Auth.class))).willReturn(responsePostDocumento);

        ResponseSetLineaFija responseSetLineaFija = new ResponseSetLineaFija();
        responseSetLineaFija.setRegistro(new RegistroLinea());
        responseSetLineaFija.getRegistro().setNumero(phonePort);

        given(lineasApi.setLineaFija(argThat(requestSetLineaFija -> requestSetLineaFija.getNumero().equals(phonePort) //
                && requestSetLineaFija.getCuarto().equals(customerExternalId) //
                && requestSetLineaFija.getContratoOficial().equals(contratoOficial)), any(Auth.class))).willReturn(responseSetLineaFija);

        // when
        Optional<String> idOrden = PTVFijoConnectorImpl.createPortLine(cliente, abonado);

        Assertions.assertThat(idOrden).isNotEmpty();
    }

    @Test
    void shouldHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final boolean expectedHasServices = true;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesPTVFijo.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, Collections.singletonList(new ServicioPTVFijoPRDTO(codService))));

        // when
        boolean hasServicesContractables = PTVFijoConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedHasServices);
    }

    @Test
    void shouldNotHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final boolean expectedNoHasServices = false;

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 1, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratablesPTVFijo.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, Collections.singletonList(new ServicioPTVFijoPRDTO(codService))));

        // when
        boolean hasServicesContractables = PTVFijoConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedNoHasServices);
    }

    private void statusLine(String currentStatusName, LineInfo.Status status) throws DataErrorException, ApiException {
        // given
        final String phone = "959416430";
        final String customerIdValor = "6022";

        final LineInfo lineInfoSearch = new LineInfo();
        lineInfoSearch.setId(phone);
        lineInfoSearch.setCustomerId(customerIdValor);

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        ResponseGetContrato responseGetContrato = new ResponseGetContrato();
        responseGetContrato.setRegistro(new ArrayList<>());

        RegistroContrato registroContrato = new RegistroContrato();
        registroContrato.setContrato("1");
        registroContrato.setTercero("45");

        responseGetContrato.getRegistro().add(registroContrato);

        given(contratosApi.getContratos(any(RequestGetContrato.class), any(Auth.class))).willReturn(responseGetContrato);

        InfoLinea infoLinea = new InfoLinea();
        infoLinea.setTlfno(phone);
        infoLinea.setEstadoLinea(currentStatusName);
        infoLinea.setHora("020000");
        infoLinea.setVentana("1210520");

        given(lineasApi.getLineas(argThat(requestGetLineas -> requestGetLineas.getContrato().equals(registroContrato.getContrato())
                && requestGetLineas.getTercero().equals(registroContrato.getTercero())), any(Auth.class)))
                        .willReturn(Collections.singletonList(infoLinea));

        LineInfo lineInfoExpected = new LineInfo();
        lineInfoExpected.setId(phone);
        lineInfoExpected.setCustomerId(customerIdValor);
        lineInfoExpected.setPhone(phone);
        lineInfoExpected.setStatus(status);

        // when
        Optional<LineInfo> lineInfo = PTVFijoConnectorImpl.statusLine(lineInfoSearch);

        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(lineInfoExpected.getId());
        Assertions.assertThat(lineInfo.get().getCustomerId()).isEqualTo(lineInfoExpected.getCustomerId());
        Assertions.assertThat(lineInfo.get().getPhone()).isEqualTo(lineInfoExpected.getPhone());
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(lineInfoExpected.getStatus());
    }

    @Test
    void shouldStatusLineACTIVEWhenStatusConfirmada() throws DataErrorException, ApiException {
        this.statusLine("confirmada", LineInfo.Status.ACTIVE);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusRechazada() throws DataErrorException, ApiException {
        this.statusLine("rechazada", LineInfo.Status.REJECTED);
    }
}
