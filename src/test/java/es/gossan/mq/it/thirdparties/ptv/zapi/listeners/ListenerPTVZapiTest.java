package es.gossan.mq.it.thirdparties.ptv.zapi.listeners;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.BDDMockito;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadoServicioCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteAtributoCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.it.data.cc.AbonadosAtributosCCService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClienteAtributoCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.thirdparties.actions.AbonadoServiceLocator;
import es.gossan.mq.it.thirdparties.service.TVAPIService;

@ExtendWith(MockitoExtension.class)
public class ListenerPTVZapiTest {

    @InjectMocks
    private ListenerPTVZapi listenerPTVZapi;

    @Mock
    private AbonadosCCService abonadosCCService;

    @Mock
    private ClientesCCService clientesCCService;

    @Mock
    private ClienteAtributoCCService clienteAtributoCCService;

    @Mock
    private AbonadoServiceLocator abonadoServiceLocator;

    @Mock
    private AbonadosAtributosCCService abonadosAtributosCCService;

    @Mock
    private TVAPIService tvAPIService;

    @Test
    public void shouldCreateUserIfNotExists() throws DataRuleException, DataErrorException {
        // given
        final long codCliente = 1009l;
        final long codAbonado = 1000l;
        final long codService = 1100l;
        final String customerCode = "89546";

        final ClienteCCDTO cliente = new ClienteCCDTO(codCliente);

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));
        final List<AbonadoServicioCCDTO> servicios = Collections.singletonList(new AbonadoServicioCCDTO(codAbonado, codService, 1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(servicios);

        BDDMockito.given(tvAPIService.hasContractableServices(servicios)).willReturn(Boolean.TRUE);

        BDDMockito.given(clientesCCService.findById(argThat(cli -> cli.getId().equals(codCliente)))).willReturn(cliente);

        BDDMockito.given(clienteAtributoCCService.find(argThat(attr -> attr.getCliente().getId().equals(codCliente))))
                .willReturn(Collections.emptyList());

        BDDMockito.given(tvAPIService.createCustomer(argThat(customer -> customer.getId().equals(codCliente)))).willReturn(customerCode);

        // when
        listenerPTVZapi.doAction(message);

        // then
        Mockito.verify(tvAPIService, Mockito.atMostOnce()).createCustomer(any(ClienteCCDTO.class));
        ArgumentCaptor<ClienteAtributoCCDTO> customerZapiId = ArgumentCaptor.forClass(ClienteAtributoCCDTO.class);
        Mockito.verify(clienteAtributoCCService).persistir(customerZapiId.capture());
        Assertions.assertThat(customerZapiId.getValue().getValue()).isEqualTo(customerCode);

    }

    @Test
    public void shouldNoCreateUserWhenHasAttr() throws DataRuleException, DataErrorException {
        // given
        final long codCliente = 1009l;
        final long codAbonado = 1000l;
        final long codService = 1100l;
        final String subscriberId = "231100";
        final String customerCode = "89546";

        final ClienteCCDTO cliente = new ClienteCCDTO(codCliente);

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));
        final List<AbonadoServicioCCDTO> servicios = Collections.singletonList(new AbonadoServicioCCDTO(codAbonado, codService, 1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(servicios);

        BDDMockito.given(tvAPIService.hasContractableServices(servicios)).willReturn(Boolean.TRUE);

        BDDMockito.given(clientesCCService.findById(argThat(cli -> cli.getId().equals(codCliente)))).willReturn(cliente);

        BDDMockito.given(clienteAtributoCCService.find(argThat(attr -> attr.getCliente().getId().equals(codCliente)))).willReturn(Collections
                .singletonList(new ClienteAtributoCCDTO(cliente, new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID), customerCode)));

        BDDMockito.given(abonadosAtributosCCService.find(argThat(attr -> attr.getAbonado().getId().equals(codAbonado)))).willReturn(Collections
                .singletonList(new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), subscriberId)));

        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNull(error);
        Mockito.verify(tvAPIService, Mockito.never()).createCustomer(Mockito.any(ClienteCCDTO.class));
        Mockito.verify(clienteAtributoCCService, Mockito.never()).create(Mockito.any(ClienteAtributoCCDTO.class));
    }

    @Test
    public void shouldCreateSubscriber() throws DataRuleException, DataErrorException {
        // given
        final long codCliente = 1009l;
        final long codAbonado = 1000l;
        final long codService = 1100l;
        final String customerCode = "89546";
        final String subscriberId = "654987";

        final ClienteCCDTO cliente = new ClienteCCDTO(codCliente);

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));
        final List<AbonadoServicioCCDTO> servicios = Collections.singletonList(new AbonadoServicioCCDTO(codAbonado, codService, 1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(servicios);

        BDDMockito.given(tvAPIService.hasContractableServices(servicios)).willReturn(Boolean.TRUE);

        BDDMockito.given(clientesCCService.findById(argThat(cli -> cli.getId().equals(codCliente)))).willReturn(cliente);

        BDDMockito.given(clienteAtributoCCService.find(argThat(attr -> attr.getCliente().getId().equals(codCliente)))).willReturn(Collections
                .singletonList(new ClienteAtributoCCDTO(cliente, new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID), customerCode)));

        BDDMockito.given(abonadosAtributosCCService.find(argThat(attr -> attr.getAbonado().getId().equals(codAbonado))))
                .willReturn(new ArrayList<>());

        BDDMockito.given(tvAPIService.createSubscriber(argThat(c -> c.getId().equals(codCliente)),
                argThat(b -> b.getId().equals(codAbonado) && !b.getServicios().isEmpty()))

        ).willReturn(crateAttributesSubscriber("User", "Passwd", subscriberId));
        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNull(error);
        Mockito.verify(abonadosCCService, Mockito.atLeastOnce()).modify(argThat(a -> a.getFecInstalacion() != null
                && UtilsEnum.instance.limpiarFecha(a.getFecInstalacion()).equals(UtilsEnum.instance.limpiarFecha(new Date()))));
    }

    private List<AbonadoAtributoCCDTO> crateAttributesSubscriber(String zapiUser, String zapiPasswd, String zapiCode) {
        List<AbonadoAtributoCCDTO> subscriberValues = new ArrayList<>(3);
        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_USER), zapiUser));
        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_PASSWD), zapiPasswd));
        subscriberValues.add(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), zapiCode));
        return subscriberValues;

    }

    @Test
    public void shouldNoCreateSubscriberWhenExistsAtrId() throws DataRuleException, DataErrorException {
        // given
        final long codCliente = 1009l;
        final long codAbonado = 1000l;
        final long codService = 1100l;
        final String customerCode = "89546";
        final String subscriberId = "654987";

        final ClienteCCDTO cliente = new ClienteCCDTO(codCliente);

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));
        final List<AbonadoServicioCCDTO> servicios = Collections.singletonList(new AbonadoServicioCCDTO(codAbonado, codService, 1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(servicios);

        BDDMockito.given(tvAPIService.hasContractableServices(servicios)).willReturn(Boolean.TRUE);

        BDDMockito.given(clientesCCService.findById(argThat(cli -> cli.getId().equals(codCliente)))).willReturn(cliente);

        BDDMockito.given(clienteAtributoCCService.find(argThat(attr -> attr.getCliente().getId().equals(codCliente)))).willReturn(Collections
                .singletonList(new ClienteAtributoCCDTO(cliente, new AtributosDTO(Constantes.Atributos.TV.ZAPI_CUSTOMER_ID), customerCode)));

        BDDMockito.given(abonadosAtributosCCService.find(argThat(attr -> attr.getAbonado().getId().equals(codAbonado)))).willReturn(Collections
                .singletonList(new AbonadoAtributoCCDTO(abonado, new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), subscriberId)));

        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNull(error);

        Mockito.verify(tvAPIService, Mockito.never()).createSubscriber(Mockito.any(ClienteCCDTO.class), Mockito.any(AbonadosCCDTO.class));
        Mockito.verify(abonadosAtributosCCService, Mockito.never()).create(Mockito.any(AbonadoAtributoCCDTO.class));
    }

    @Test
    public void shouldErrorWhenSubscriberNotExists() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(null);

        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNotNull(error);
        Assertions.assertThat(error.getName()).isNotNull();
        Assertions.assertThat(error.getDetail()).isNotNull();
    }

    @Test
    public void shouldNoActionWhenNoService() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;
        final long codCliente = 1009l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);
        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(Collections.emptyList());
        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNull(error);
        Mockito.verifyNoInteractions(tvAPIService);

    }

    @Test
    public void shouldNoActionWhenNoHasServicesContractables() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;
        final long codService = 1100l;
        final long codCliente = 1009l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setCliente(new ClienteCCDTO(codCliente));

        final List<AbonadoServicioCCDTO> servicios = Collections.singletonList(new AbonadoServicioCCDTO(codAbonado, codService, 1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.CREAR_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);
        BDDMockito.given(abonadoServiceLocator.acquireServices(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(servicios);
        BDDMockito.given(tvAPIService.hasContractableServices(servicios)).willReturn(Boolean.FALSE);

        // when
        ErrorMQDTO error = listenerPTVZapi.doAction(message);

        // then
        assertNull(error);
        Mockito.verifyNoInteractions(clientesCCService);
        Mockito.verify(tvAPIService, Mockito.never()).createCustomer(Mockito.any(ClienteCCDTO.class));

    }
}
