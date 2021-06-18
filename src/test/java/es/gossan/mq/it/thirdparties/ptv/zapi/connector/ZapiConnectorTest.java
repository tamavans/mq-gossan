package es.gossan.mq.it.thirdparties.ptv.zapi.connector;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.StringUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.dto.app.pr.ServicioPTVZapiPRDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.it.zapi.ZapiDataException;
import es.gossan.it.zapi.ZapiService;
import es.gossan.it.zapi.model.DeleteSubscriber;
import es.gossan.it.zapi.model.DeviceConfig;
import es.gossan.it.zapi.model.Packages;
import es.gossan.it.zapi.model.ResponseContracts;
import es.gossan.it.zapi.model.ResponseContracts.Contracts;
import es.gossan.it.zapi.model.ResponseRegion;
import es.gossan.it.zapi.model.ResponseSubscriber;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.pr.ServicioPTVZapiPRService;

@ExtendWith(MockitoExtension.class)
public class ZapiConnectorTest {

    private ZapiConnector zapiConnector;

    @Mock
    private ZapiService zapiService;

    @Mock
    private ServicioPTVZapiPRService servicioPTVZapiPRService;

    @BeforeEach
    void setUp() {
        zapiConnector = new ZapiConnector(zapiService, servicioPTVZapiPRService);
    }

    @Test
    void shouldUserPasswdWhenCreateNewSubscriberWithoutDevice() throws DataRuleException, DataErrorException, ZapiDataException {
        // given
        final long contractedService = 2000l;
        final String zapiServiceCode = "654321";
        final String zapiCustomerCode = "9999998";
        final String zapiRegionCode = "001";

        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        final ClienteAtributoCCDTO attrZapiCustomerCode = new ClienteAtributoCCDTO();
        attrZapiCustomerCode.setAtributo(new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID));
        attrZapiCustomerCode.setValue(zapiCustomerCode);
        customer.addAtribute(attrZapiCustomerCode);

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setPaquete(new PaquetesMKDTO(3000l));
        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, contractedService, 1l)));

        given(servicioPTVZapiPRService.findAll()).willReturn(Collections.singletonList(new ServicioPTVZapiPRDTO(contractedService, zapiServiceCode)));

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract(zapiServiceCode)));
        given(zapiService.region(zapiServiceCode)).willReturn(Optional.of(createResponseRegion(zapiRegionCode)));
        given(zapiService.createSubscriber(argThat(cli -> true))).willReturn(Optional.of(createResponseSubscriber()));
        given(zapiService.packages(zapiServiceCode)).willReturn(Optional.of(createPackages(zapiServiceCode)));

        // when
        List<AbonadoAtributoCCDTO> subscriberValues = zapiConnector.createSubscriber(customer, subscriber);

        // then
        assertNotNull(subscriberValues);
        Assertions.assertThat(subscriberValues.size()).isEqualTo(3);
        subscriber.setAtributos(subscriberValues);

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE))
                .hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_USER)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_USER)).hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_PASSWD)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_PASSWD)).hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        verify(zapiService, atLeastOnce()).contracts();
        verify(zapiService, atLeastOnce()).region(zapiServiceCode);
        verify(zapiService, atLeastOnce()).createSubscriber(argThat(zapiSubscriber -> zapiSubscriber.getContrato().equals(zapiServiceCode)
                && zapiSubscriber.getCuarto().equals(zapiCustomerCode) && zapiSubscriber.getRegion().equals(zapiRegionCode)));

        verify(zapiService, atLeastOnce()).addPackage(argThat(p -> StringUtils.isNotBlank(p.getContract()) && StringUtils.isNotBlank(p.getCode())
                && StringUtils.isNotBlank(p.getSubscriberCode()) && StringUtils.isNotBlank(p.getType())));

        verify(zapiService, never()).createDevice(any(DeviceConfig.class));

    }

    private ResponseContracts.Detalle createResponseContract(final String contractCode) {
        final ResponseContracts.Detalle repsonseContract = new ResponseContracts.Detalle();
        Contracts contracts = new ResponseContracts.Contracts();
        contracts.setContrato(contractCode);
        contracts.setLocalidad("LALAL");
        contracts.setTercero("321654");
        contracts.setCttprv("cttv0987325");
        repsonseContract.setContrato(Collections.singletonList(contracts));
        return repsonseContract;
    }

    private ResponseRegion.Detalle createResponseRegion(final String zapiRegionCode) {
        final ResponseRegion.Detalle regions = new ResponseRegion.Detalle();
        ResponseRegion.Region regionInfo = new ResponseRegion.Region();
        regionInfo.setReferencia(zapiRegionCode);
        regions.setRegiones(Collections.singletonList(regionInfo));
        return regions;
    }

    private ResponseSubscriber.Detalle createResponseSubscriber() {
        final ResponseSubscriber.Detalle responseSubscriber = new ResponseSubscriber.Detalle();
        responseSubscriber.setSuscriber(new ResponseSubscriber.Subscriber());
        responseSubscriber.getSuscriber().setPassword(UUID.randomUUID().toString());
        responseSubscriber.getSuscriber().setUsuario(UUID.randomUUID().toString());
        responseSubscriber.getSuscriber().setPeticion(UUID.randomUUID().toString());
        return responseSubscriber;
    }

    private Packages.Detalle createPackages(String codPack) {
        final Packages.Detalle responsePackage = new Packages.Detalle();
        final Packages.PackageDetail packageDetail = new Packages.PackageDetail();
        packageDetail.setCodigo(codPack);
        packageDetail.setDescripcion("TV BASIC");
        packageDetail.setTipo("TV");
        responsePackage.setPaquetes(Collections.singletonList(packageDetail));
        return responsePackage;
    }

    @Test
    void shouldUserPasswdWhenCreateNewSubscriberWithDevice() throws DataRuleException, DataErrorException, ZapiDataException {
        // given
        final long contractedService = 2000l;
        final String zapiContractCode = "654321";
        final String zapiCustomerCode = "9999998";
        final String zapiRegionCode = "001";
        final String zapiDeviceCode = "123001";

        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        final ClienteAtributoCCDTO attrZapiCustomerCode = new ClienteAtributoCCDTO();
        attrZapiCustomerCode.setAtributo(new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID));
        attrZapiCustomerCode.setValue(zapiCustomerCode);
        customer.addAtribute(attrZapiCustomerCode);

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setPaquete(new PaquetesMKDTO(3000l));
        subscriber.setServicios(Collections.singletonList(new AbonadoServicioCCDTO(1l, contractedService, 1l)));

        AbonadoAtributoCCDTO setTopBox = new AbonadoAtributoCCDTO();
        setTopBox.setAtributo(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX));
        setTopBox.setValue(zapiDeviceCode);
        subscriber.addAttribute(setTopBox);

        final ResponseSubscriber.Detalle responseSubscriber = createResponseSubscriber();

        given(servicioPTVZapiPRService.findAll())
                .willReturn(Collections.singletonList(new ServicioPTVZapiPRDTO(contractedService, zapiContractCode)));

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract(zapiContractCode)));
        given(zapiService.region(zapiContractCode)).willReturn(Optional.of(createResponseRegion(zapiRegionCode)));
        given(zapiService.createSubscriber(argThat(cli -> true))).willReturn(Optional.of(responseSubscriber));
        given(zapiService.packages(zapiContractCode)).willReturn(Optional.of(createPackages(zapiContractCode)));

        // when
        List<AbonadoAtributoCCDTO> subscriberValues = zapiConnector.createSubscriber(customer, subscriber);

        // then
        assertNotNull(subscriberValues);
        Assertions.assertThat(subscriberValues.size()).isEqualTo(3);
        subscriber.setAtributos(subscriberValues);

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE))
                .hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_USER)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_USER)).hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_PASSWD)).isNotEmpty();
        Assertions.assertThat(subscriber.getAttribute(Constantes.Atributos.TV.ZAPI_PASSWD)).hasValueSatisfying(atr -> StringUtils.isNotBlank(atr));

        verify(zapiService, atLeastOnce()).contracts();
        verify(zapiService, atLeastOnce()).region(zapiContractCode);
        verify(zapiService, atLeastOnce()).createSubscriber(argThat(zapiSubscriber -> zapiSubscriber.getContrato().equals(zapiContractCode)
                && zapiSubscriber.getCuarto().equals(zapiCustomerCode) && zapiSubscriber.getRegion().equals(zapiRegionCode)));

        verify(zapiService, atLeastOnce()).addPackage(argThat(p -> StringUtils.isNotBlank(p.getContract()) && StringUtils.isNotBlank(p.getCode())
                && StringUtils.isNotBlank(p.getSubscriberCode()) && StringUtils.isNotBlank(p.getType())));

        verify(zapiService, atLeastOnce()).createDevice(argThat(device ->

        device.getSubscriberCode().equals(responseSubscriber.getSuscriber().getPeticion())

                && device.getDeviceId().equals(zapiDeviceCode)

                && device.getContract().equals(zapiContractCode)

        ));

    }

    @Test
    void shouldExternalIdWhenCreateCustomer() throws DataErrorException, ZapiDataException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtNombre("Prueba");
        customer.setTxtApellido("Apellido");
        customer.setTxtLastApellido("Apellido2");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTxtEmail("jmsanchez@gossan.es");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));
        final String expectedId = "12345";

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract("321654")));
        given(zapiService.createCustomer(argThat(zapiCustomer -> zapiCustomer.getNombre().equals(customer.getTxtNombre())
                && zapiCustomer.getApellido1().equals(customer.getTxtApellido()) && zapiCustomer.getApellido2().equals(customer.getTxtLastApellido())
                && zapiCustomer.getDocumento().equals(customer.getTxtIndfiscal()) && StringUtils.isNotBlank(zapiCustomer.getTipoDocumento()))))
                        .willReturn(Optional.of(expectedId));

        // when
        final String result = zapiConnector.createCustomer(customer);

        // then
        verify(zapiService, atLeastOnce()).createCustomer(argThat(zapiCustomer -> zapiCustomer.getNombre().equals(customer.getTxtNombre())
                && zapiCustomer.getApellido1().equals(customer.getTxtApellido()) && zapiCustomer.getApellido2().equals(customer.getTxtLastApellido())
                && zapiCustomer.getDocumento().equals(customer.getTxtIndfiscal()) && StringUtils.isNotBlank(zapiCustomer.getTipoDocumento())));

        Assertions.assertThat(expectedId).isEqualTo(result);
    }

    @Test
    void shouldThrowExceptionWhenCreateCustomerNoResult() throws DataErrorException, ZapiDataException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtNombre("Prueba");
        customer.setTxtApellido("Apellido");
        customer.setTxtLastApellido("Apellido2");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTxtEmail("jmsanchez@gossan.es");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract("321654")));
        given(zapiService.createCustomer(argThat(zapiCustomer -> zapiCustomer.getNombre().equals(customer.getTxtNombre())
                && zapiCustomer.getApellido1().equals(customer.getTxtApellido()) && zapiCustomer.getApellido2().equals(customer.getTxtLastApellido())
                && zapiCustomer.getDocumento().equals(customer.getTxtIndfiscal()) && StringUtils.isNotBlank(zapiCustomer.getTipoDocumento()))))
                        .willReturn(Optional.empty());

        // when
        org.junit.jupiter.api.Assertions.assertThrows(DataErrorException.class, () -> {
            zapiConnector.createCustomer(customer);
        });

    }

    @Test
    void shouldThrowExceptionWhenCreateCustomerNoContract() throws DataErrorException, ZapiDataException {
        // given
        final ClienteCCDTO customer = new ClienteCCDTO(1l);
        customer.setTxtNombre("Prueba");
        customer.setTxtApellido("Apellido");
        customer.setTxtLastApellido("Apellido2");
        customer.setTxtIndfiscal("12345678Z");
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), ""));

        given(zapiService.contracts()).willReturn(Optional.empty());

        // when
        org.junit.jupiter.api.Assertions.assertThrows(DataErrorException.class, () -> {
            zapiConnector.createCustomer(customer);
        });

        verify(zapiService, never()).createCustomer(argThat(zapiCustomer -> true));

    }

    @Test
    void shouldHaveContractableServices() throws DataRuleException, DataErrorException {
        final long codService = 1l;
        List<AbonadoServicioCCDTO> serviciosContratatados = Collections.singletonList(new AbonadoServicioCCDTO(1l, codService, 1l));
        boolean expected = true;

        given(servicioPTVZapiPRService.findAll()).willReturn(Collections.singletonList(new ServicioPTVZapiPRDTO(codService, "TV ALL")));

        boolean hasServices = zapiConnector.hasContractableServices(serviciosContratatados);

        Assertions.assertThat(expected).isEqualTo(hasServices);
    }

    @Test
    void shouldNoHaveContractableServices() throws DataRuleException, DataErrorException {
        final long codService = 1l;
        List<AbonadoServicioCCDTO> serviciosContratatados = Collections.singletonList(new AbonadoServicioCCDTO(1l, codService, 1l));
        boolean expected = false;

        given(servicioPTVZapiPRService.findAll()).willReturn(Collections.singletonList(new ServicioPTVZapiPRDTO(99l, "TV ALL")));

        boolean hasServices = zapiConnector.hasContractableServices(serviciosContratatados);

        Assertions.assertThat(expected).isEqualTo(hasServices);
    }

    @Test
    void shouldNoHaveContractableServicesWhenIsEmpty() throws DataRuleException, DataErrorException {
        List<AbonadoServicioCCDTO> serviciosContratatados = Collections.emptyList();
        boolean expected = false;

        boolean hasServices = zapiConnector.hasContractableServices(serviciosContratatados);

        Assertions.assertThat(expected).isEqualTo(hasServices);
    }

    @Test
    void shouldUnsubscribeTV() throws DataRuleException, DataErrorException, ZapiDataException {
        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        final String contract = UUID.randomUUID().toString();
        final String user = UUID.randomUUID().toString();

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract(contract)));

        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), user));

        zapiConnector.unsuscribeServices(subscriber);

        ArgumentCaptor<DeleteSubscriber> deviceUnsubscriber = ArgumentCaptor.forClass(DeleteSubscriber.class);
        verify(zapiService).deleteSubscriber(deviceUnsubscriber.capture());
        Assertions.assertThat(deviceUnsubscriber.getValue()).isNotNull();
        Assertions.assertThat(deviceUnsubscriber.getValue().getContratct()).isEqualTo(contract);
        Assertions.assertThat(deviceUnsubscriber.getValue().getSubscriberCode()).isEqualTo(user);

        verify(zapiService, never()).deleteDevice(any(DeviceConfig.class));
    }

    @Test
    void shouldUnsubscribeTVWithDevice() throws DataRuleException, DataErrorException, ZapiDataException {
        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        final String contract = UUID.randomUUID().toString();
        final String user = UUID.randomUUID().toString();
        final String device = UUID.randomUUID().toString();

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract(contract)));

        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), user));
        subscriber.addAttribute(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX), device));

        zapiConnector.unsuscribeServices(subscriber);

        ArgumentCaptor<DeleteSubscriber> deleteSubscriber = ArgumentCaptor.forClass(DeleteSubscriber.class);
        verify(zapiService).deleteSubscriber(deleteSubscriber.capture());
        Assertions.assertThat(deleteSubscriber.getValue()).isNotNull();
        Assertions.assertThat(deleteSubscriber.getValue().getContratct()).isEqualTo(contract);
        Assertions.assertThat(deleteSubscriber.getValue().getSubscriberCode()).isEqualTo(user);

        ArgumentCaptor<DeviceConfig> deviceUnsubscriber = ArgumentCaptor.forClass(DeviceConfig.class);
        verify(zapiService).deleteDevice(deviceUnsubscriber.capture());
        Assertions.assertThat(deviceUnsubscriber.getValue()).isNotNull();
        Assertions.assertThat(deviceUnsubscriber.getValue().getContract()).isEqualTo(contract);
        Assertions.assertThat(deviceUnsubscriber.getValue().getSubscriberCode()).isEqualTo(user);
        Assertions.assertThat(deviceUnsubscriber.getValue().getDeviceId()).isEqualTo(device);

    }

    @Test
    void shouldGetErrorWhenUnsubscribe() throws DataRuleException, DataErrorException, ZapiDataException {
        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        final String contract = UUID.randomUUID().toString();

        given(zapiService.contracts()).willReturn(Optional.of(createResponseContract(contract)));

        Throwable error = Assertions.catchThrowable(() -> zapiConnector.unsuscribeServices(subscriber));

        Assertions.assertThat(error).isInstanceOf(DataErrorException.class).hasMessage("No Zapi user");
    }
}
