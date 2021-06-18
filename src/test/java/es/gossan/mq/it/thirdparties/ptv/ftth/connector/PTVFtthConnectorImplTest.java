package es.gossan.mq.it.thirdparties.ptv.ftth.connector;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.ge.direccion.TipoDireccionEnum;
import es.gossan.common.dto.app.pr.ServicioPTVFtthPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.telecom.ptv.ftth.client.ApiException;
import es.gossan.it.telecom.ptv.ftth.client.api.CoberturaApi;
import es.gossan.it.telecom.ptv.ftth.client.api.SubscripcionesApi;
import es.gossan.it.telecom.ptv.ftth.client.model.Auth;
import es.gossan.it.telecom.ptv.ftth.client.model.NormalizedAddress;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestCreateSubscription;
import es.gossan.it.telecom.ptv.ftth.client.model.RequestNormalizedAddress;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseCoverage;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseCreateSubscription;
import es.gossan.it.telecom.ptv.ftth.client.model.ResponseOrderStatus;
import es.gossan.mq.it.data.cc.GestionDocumentalCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.model.FtthInfo;
import es.gossan.mq.it.thirdparties.ptv.ftth.actions.ServiciosContratablesPTVFtth;
import es.gossan.mq.test.utils.ClienteTestHelper;
import es.gossan.mq.test.utils.DireccionesTestHelper;

@ExtendWith(MockitoExtension.class)
class PTVFtthConnectorImplTest {

    PTVFtthConnectorImpl pTVFtthConnectorImpl;

    @Mock
    GestionDocumentalCCService gestionDocumentalCCService;
    @Mock
    ServiciosContratablesPTVFtth serviciosContratables;
    @Mock
    PTVFtthAuthenticationService authenticationService;
    @Mock
    SubscripcionesApi subscripcionesApi;
    @Mock
    CoberturaApi coberturaApi;

    @BeforeEach
    void setUp() {
        pTVFtthConnectorImpl = new PTVFtthConnectorImpl("", //
                serviciosContratables, //
                authenticationService, //
                subscripcionesApi, //
                coberturaApi);
    }

    @Test
    void shouldCreateService() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String contratoPtv = "1";
        final long gossanService = 2l;
        final String ptvService = "3";
        final String idDireccionPtv = "4";
        final String idOrderPtv = "5";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtv));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(authenticationService.getContrato()).willReturn(contratoPtv);

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();
        serviciosDisponibles.put(gossanService, new ArrayList<>());
        serviciosDisponibles.get(gossanService).add(new ServicioPTVFtthPRDTO(gossanService, ptvService));

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        final List<NormalizedAddress> listNormalizedAddress = new ArrayList<>();
        NormalizedAddress normalizedAddress = new NormalizedAddress();
        normalizedAddress.setRefID(idDireccionPtv);
        listNormalizedAddress.add(normalizedAddress);

        given(coberturaApi.normalizedAddress(any(RequestNormalizedAddress.class), any(Auth.class))).willReturn(listNormalizedAddress);

        final ResponseCoverage responseCoverage = new ResponseCoverage();
        responseCoverage.setStatus("true");

        given(coberturaApi.coverage(any(NormalizedAddress.class), any(Auth.class))).willReturn(responseCoverage);

        ResponseCreateSubscription responseCreateSubscription = new ResponseCreateSubscription();
        ResponseCreateSubscription.Detalle responseCreateSubscriptionDetalle = new ResponseCreateSubscription.Detalle();
        responseCreateSubscriptionDetalle.setNumPeticion(idOrderPtv);
        responseCreateSubscription.setDetalle(responseCreateSubscriptionDetalle);

        given(subscripcionesApi.createSubscription(any(RequestCreateSubscription.class), any(Auth.class))).willReturn(responseCreateSubscription);

        // when
        Optional<String> responseCreateSuscription = pTVFtthConnectorImpl.createSuscription(cliente, abonado);

        Assertions.assertThat(responseCreateSuscription.get()).isEqualTo(idOrderPtv);
    }

    @Test
    void shouldErrTarifaNoEncontradaCreateService1() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long gossanService = 2l;
        final String idDireccionPtv = "4";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtv));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        // when
        Throwable error = Assertions.catchThrowable(() -> pTVFtthConnectorImpl.createSuscription(cliente, abonado));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Tarifa no encontrada");
    }

    @Test
    void shouldErrTarifaNoEncontradaCreateService2() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long gossanServiceAbonado = 2l;
        final long gossanServiceServiciosDisponible = 22l;
        final String ptvService = "3";
        final String idDireccionPtv = "4";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanServiceAbonado, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtv));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();
        serviciosDisponibles.put(gossanServiceServiciosDisponible, new ArrayList<>());
        serviciosDisponibles.get(gossanServiceServiciosDisponible).add(new ServicioPTVFtthPRDTO(gossanServiceServiciosDisponible, ptvService));

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        // when
        Throwable error = Assertions.catchThrowable(() -> pTVFtthConnectorImpl.createSuscription(cliente, abonado));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Tarifa no encontrada");
    }

    @Test
    void shouldErrDireccionNoencontradaCreateService1() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String contratoPtv = "1";
        final long gossanService = 2l;
        final String ptvService = "3";
        final String idDireccionPtv = "4";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtv));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(authenticationService.getContrato()).willReturn(contratoPtv);

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();
        serviciosDisponibles.put(gossanService, new ArrayList<>());
        serviciosDisponibles.get(gossanService).add(new ServicioPTVFtthPRDTO(gossanService, ptvService));

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        final List<NormalizedAddress> listNormalizedAddress = new ArrayList<>();

        given(coberturaApi.normalizedAddress(any(RequestNormalizedAddress.class), any(Auth.class))).willReturn(listNormalizedAddress);

        // when
        Throwable error = Assertions.catchThrowable(() -> pTVFtthConnectorImpl.createSuscription(cliente, abonado));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Dirección no encontrada");
    }

    @Test
    void shouldErrDireccionNoencontradaCreateService2() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String contratoPtv = "1";
        final long gossanService = 2l;
        final String ptvService = "3";
        final String idDireccionPtvAbonado = "4";
        final String idDireccionPtvNormalizedAddress = "44";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtvAbonado));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(authenticationService.getContrato()).willReturn(contratoPtv);

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();
        serviciosDisponibles.put(gossanService, new ArrayList<>());
        serviciosDisponibles.get(gossanService).add(new ServicioPTVFtthPRDTO(gossanService, ptvService));

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        final List<NormalizedAddress> listNormalizedAddress = new ArrayList<>();
        NormalizedAddress normalizedAddress = new NormalizedAddress();
        normalizedAddress.setRefID(idDireccionPtvNormalizedAddress);
        listNormalizedAddress.add(normalizedAddress);

        given(coberturaApi.normalizedAddress(any(RequestNormalizedAddress.class), any(Auth.class))).willReturn(listNormalizedAddress);

        // when
        Throwable error = Assertions.catchThrowable(() -> pTVFtthConnectorImpl.createSuscription(cliente, abonado));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Dirección no encontrada");
    }

    @Test
    void shouldErrDireccionSinoverturaCreateService() throws DataRuleException, DataErrorException, ApiException {
        // given
        final String contratoPtv = "1";
        final long gossanService = 2l;
        final String ptvService = "3";
        final String idDireccionPtv = "4";

        final ClienteCCDTO cliente = ClienteTestHelper.build.createValid();

        final AbonadosCCDTO abonado = new AbonadosCCDTO();
        abonado.setCliente(cliente);
        abonado.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, gossanService, 1l)));
        abonado.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.Ftth.ADDRESS_ID), idDireccionPtv));
        abonado.setDireccion(DireccionesTestHelper.build.createValidAddress(TipoDireccionEnum.INSTALACION));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        given(authenticationService.getContrato()).willReturn(contratoPtv);

        final Map<Long, List<ServicioPTVFtthPRDTO>> serviciosDisponibles = new HashMap<>();
        serviciosDisponibles.put(gossanService, new ArrayList<>());
        serviciosDisponibles.get(gossanService).add(new ServicioPTVFtthPRDTO(gossanService, ptvService));

        given(serviciosContratables.serviciosDisponibles()).willReturn(serviciosDisponibles);

        final List<NormalizedAddress> listNormalizedAddress = new ArrayList<>();
        NormalizedAddress normalizedAddress = new NormalizedAddress();
        normalizedAddress.setRefID(idDireccionPtv);
        listNormalizedAddress.add(normalizedAddress);

        given(coberturaApi.normalizedAddress(any(RequestNormalizedAddress.class), any(Auth.class))).willReturn(listNormalizedAddress);

        final ResponseCoverage responseCoverage = new ResponseCoverage();
        responseCoverage.setStatus("false");

        given(coberturaApi.coverage(any(NormalizedAddress.class), any(Auth.class))).willReturn(responseCoverage);

        // when
        Throwable error = Assertions.catchThrowable(() -> pTVFtthConnectorImpl.createSuscription(cliente, abonado));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("Direccion sin covertura");
    }

    @Test
    void shouldHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final String refServicePTV = "98";

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratables.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, Collections.singletonList(new ServicioPTVFtthPRDTO(codService, refServicePTV))));

        // when
        final boolean expectedHasServices = true;

        boolean hasServicesContractables = pTVFtthConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedHasServices);
    }

    @Test
    void shouldNotHasContractableServices() throws DataRuleException, DataErrorException, ApiException {
        // given
        final long codService = 97l;
        final String refServicePTV = "98";

        final List<AbonadoServicioCCDTO> subscriberServices = new ArrayList<>();
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 1, 1l));
        subscriberServices.add(new AbonadoServicioCCDTO(1l, codService + 2, 1l));

        given(serviciosContratables.serviciosDisponibles())
                .willReturn(Collections.singletonMap(codService, Collections.singletonList(new ServicioPTVFtthPRDTO(codService, refServicePTV))));

        // when
        final boolean expectedNoHasServices = false;

        boolean hasServicesContractables = pTVFtthConnectorImpl.hasContractableServices(subscriberServices);

        Assertions.assertThat(hasServicesContractables).isEqualTo(expectedNoHasServices);
    }

    private void statusLine(String currentStatusName, FtthInfo.Status status) throws DataErrorException, ApiException, ParseException {
        // given
        final String infoLineaId = "123456789";
        final String orderStatusProcessDateStr = "2021-05-14T16:33:47+02:00";
        final Date orderStatusProcessDate = new SimpleDateFormat("yyyy-MM-dd").parse(StringUtils.left(orderStatusProcessDateStr, 10));

        given(authenticationService.getAuth()).willReturn(new Auth("user", "pass", "token"));

        ResponseOrderStatus responseOrderStatus = new ResponseOrderStatus();
        responseOrderStatus.setStatus(currentStatusName);
        responseOrderStatus.setProcessDate(orderStatusProcessDateStr);

        given(subscripcionesApi.orderStatus(argThat(requestOrderStatus -> requestOrderStatus.getSuscriptionID().equals(infoLineaId)),
                any(Auth.class))).willReturn(responseOrderStatus);

        // when
        final FtthInfo lineInfoSearch = new FtthInfo();
        lineInfoSearch.setId(infoLineaId);

        final FtthInfo lineInfoExpected = new FtthInfo();
        lineInfoExpected.setId(infoLineaId);
        lineInfoExpected.setStatus(status);

        if (status.equals(FtthInfo.Status.ACTIVE)) {
            lineInfoExpected.setActiveDate(orderStatusProcessDate);
        }

        Optional<FtthInfo> lineInfo = pTVFtthConnectorImpl.statusService(lineInfoSearch);

        Assertions.assertThat(lineInfo.get().getId()).isEqualTo(lineInfoExpected.getId());
        Assertions.assertThat(lineInfo.get().getStatus()).isEqualTo(lineInfoExpected.getStatus());
        Assertions.assertThat(lineInfo.get().getActiveDate()).isEqualTo(lineInfoExpected.getActiveDate());
    }

    @Test
    void shouldStatusLineACTIVEWhenStatusConfirmada() throws DataErrorException, ApiException, ParseException {
        this.statusLine("processed", FtthInfo.Status.ACTIVE);
    }

    @Test
    void shouldStatusLineREJECTEDWhenStatusRechazada() throws DataErrorException, ApiException, ParseException {
        this.statusLine("", FtthInfo.Status.REJECTED);
    }
}
