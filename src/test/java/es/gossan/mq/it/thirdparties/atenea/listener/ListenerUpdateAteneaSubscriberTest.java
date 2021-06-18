package es.gossan.mq.it.thirdparties.atenea.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.BDDMockito;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificacionEnum;
import es.gossan.common.dto.app.cc.clientes.TipoIdentificadorCCDTO;
import es.gossan.common.dto.app.ge.direccion.PaisGEDTO;
import es.gossan.common.dto.app.pr.ProvisionEnum;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.cc.ClientesCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.ge.PaisGEService;
import es.gossan.mq.it.thirdparties.atenea.connector.AteneaConnector;
import es.gossan.mq.it.thirdparties.atenea.factory.AteneaFactory;

@ExtendWith(MockitoExtension.class)
public class ListenerUpdateAteneaSubscriberTest {

    @InjectMocks
    private ListenerUpdateAteneaSubscriber listenerUpdateAteneaSubscriber;

    @Mock
    private AteneaConnector ateneaConnector;
    @Mock
    private AteneaFactory ateneaFactory;
    @Mock
    private ClientesCCService clientesCCService;
    @Mock
    private AbonadosCCService abonadosCCService;
    @Mock
    private PaisGEService paisGEService;
    @Mock
    private MailService mailService;

    @Test
    public void shouldGetErrorWhenCustomerNotExists() {
        // given
        final long codCliente = 3l;

        // when
        ErrorMQDTO error = listenerUpdateAteneaSubscriber.doAction(getCustomerMessage(codCliente));
        // then
        Assertions.assertThat(error).isNotNull();
        Assertions.assertThat(error.getDetail()).isNotNull().isEqualTo("No existe");
    }

    @Test
    public void shouldNoActionWhenNoSubscriber() throws DataRuleException, DataErrorException {
        // given
        final long customerId = 3l;

        final ClienteCCDTO customer = createCustomer(customerId);

        BDDMockito.given(clientesCCService.findById(argThat(cst -> cst.getId().equals(customerId)))).willReturn(customer);
        BDDMockito.given(abonadosCCService.findBasic(argThat(ab -> ab.getCliente().getId().equals(customerId)))).willReturn(Collections.emptyList());

        // when
        ErrorMQDTO error = listenerUpdateAteneaSubscriber.doAction(getCustomerMessage(customerId));

        // then
        Assertions.assertThat(error).isNull();
        verify(ateneaConnector, never()).updateCustomer(any(ClienteCCDTO.class));
    }

    @Test
    public void shouldNoActionWhenNoProvision() throws DataRuleException, DataErrorException {
        // given
        final long customerId = 3l;

        final ClienteCCDTO customer = createCustomer(customerId);

        BDDMockito.given(clientesCCService.findById(argThat(cst -> cst.getId().equals(customerId)))).willReturn(customer);
        BDDMockito.given(abonadosCCService.findBasic(argThat(ab -> ab.getCliente().getId().equals(customerId)))).willReturn(createSubscribers());
        // BDDMockito.given(ateneaFactory.getConnector(any())).willReturn(ateneaConnector);

        // when
        ErrorMQDTO error = listenerUpdateAteneaSubscriber.doAction(getCustomerMessage(customerId));

        // then
        Assertions.assertThat(error).isNull();
        verify(ateneaConnector, never()).updateCustomer(any(ClienteCCDTO.class));
    }

    @Test
    public void shouldUpdateCustomerWhenSubscriberHasAteneaProvision() throws DataRuleException, DataErrorException {
        // given
        final long customerId = 3l;

        final ClienteCCDTO customer = createCustomer(customerId);

        final AbonadosCCDTO subscriber = new AbonadosCCDTO(2l);
        subscriber.setCodProvision(ProvisionEnum.ATENEA.getValue());

        BDDMockito.given(clientesCCService.findById(argThat(cst -> cst.getId().equals(customerId)))).willReturn(customer);
        BDDMockito.given(abonadosCCService.findBasic(argThat(ab -> ab.getCliente().getId().equals(customerId))))
                .willReturn(Collections.singletonList(subscriber));
        BDDMockito.given(ateneaFactory.getConnector(any())).willReturn(ateneaConnector);
        BDDMockito.given(paisGEService.findById(argThat(pais -> pais.getId().equals(customer.getNacionalidad().getId()))))
                .willReturn(new PaisGEDTO(customer.getNacionalidad().getId(), UUID.randomUUID().toString(), null));

        // when
        ErrorMQDTO error = listenerUpdateAteneaSubscriber.doAction(getCustomerMessage(customerId));

        // then
        Assertions.assertThat(error).isNull();
        ArgumentCaptor<ClienteCCDTO> updateCustomer = ArgumentCaptor.forClass(ClienteCCDTO.class);
        verify(ateneaConnector).updateCustomer(updateCustomer.capture());

        Assertions.assertThat(updateCustomer.getValue().getTxtNombre()).isEqualTo(customer.getTxtNombre());
        Assertions.assertThat(updateCustomer.getValue().getTxtApellido()).isEqualTo(customer.getTxtApellido());
        Assertions.assertThat(updateCustomer.getValue().getTxtLastApellido()).isEqualTo(customer.getTxtLastApellido());
        Assertions.assertThat(updateCustomer.getValue().getTxtIndfiscal()).isEqualTo(customer.getTxtIndfiscal());

        Assertions.assertThat(updateCustomer.getValue().getTipoIdentificador()).isNotNull();
        Assertions.assertThat(updateCustomer.getValue().getTipoIdentificador().getId()).isNotNull()
                .isEqualTo(customer.getTipoIdentificador().getId());

        Assertions.assertThat(updateCustomer.getValue().getNacionalidad()).isNotNull();
        Assertions.assertThat(updateCustomer.getValue().getNacionalidad().getName()).isNotNull().isEqualTo(customer.getNacionalidad().getName());
    }

    private ClienteCCDTO createCustomer(long customerId) {
        ClienteCCDTO customer = new ClienteCCDTO(customerId);
        customer.setCodSec(2l);
        customer.setTxtNombre(UUID.randomUUID().toString());
        customer.setTxtApellido(UUID.randomUUID().toString());
        customer.setTxtLastApellido(UUID.randomUUID().toString());
        customer.setTxtIndfiscal(UUID.randomUUID().toString());
        customer.setTipoIdentificador(new TipoIdentificadorCCDTO(TipoIdentificacionEnum.DNI.getValue(), null));

        customer.setNacionalidad(new PaisGEDTO(1l));

        return customer;
    }

    private List<AbonadosCCDTO> createSubscribers() {
        List<AbonadosCCDTO> cases = new ArrayList<>(3);
        AbonadosCCDTO subscriber = new AbonadosCCDTO(1l);
        subscriber.setCodProvision(ProvisionEnum.FELIX.getValue());
        cases.add(subscriber);

        subscriber = new AbonadosCCDTO(2l);
        subscriber.setCodProvision(ProvisionEnum.ATENEA.getValue());
        subscriber.setFecBaja(new Date());
        cases.add(subscriber);

        subscriber = new AbonadosCCDTO(3l);
        subscriber.setCodProvision(null);
        cases.add(subscriber);

        return cases;
    }

    private MessageMQDTO getCustomerMessage(long customerId) {
        return new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_CLIENTE, customerId),
                new QueueMQDTO(ConstantesMQ.Queues.EDITAR_CLIENTE));
    }
}
