package es.gossan.mq.it.thirdparties.ptv.zapi.listeners;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadoAtributoCCDTO;
import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.AtributosDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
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
public class ListenerPTVZapiUnsubscribeTest {

    @InjectMocks
    private ListenerPTVZapiUnsubscribe listenerPTVZapiUnsubscribe;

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
    void shouldUnscriberTVWhenAbonadoHasDateOfDeletion() throws DataRuleException, DataErrorException {
        long codAbonado = 9l;
        String subscriberCode = UUID.randomUUID().toString();

        given(abonadosCCService.getMinimalById(argThat(dto -> dto.getId().longValue() == codAbonado))).willReturn(createSubscriber(codAbonado));
        given(abonadosAtributosCCService.find(argThat(dto -> dto.getAbonado().getId().longValue() == codAbonado))).willReturn(
                Collections.singletonList(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), subscriberCode)));

        ErrorMQDTO error = listenerPTVZapiUnsubscribe
                .doAction(new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado), new QueueMQDTO()));

        Assertions.assertThat(error).isNull();

        verify(tvAPIService).unsuscribeServices(argThat(ab -> ab.getId().longValue() == codAbonado));

        ArgumentCaptor<AbonadoAtributoCCDTO> subscriberAttributes = ArgumentCaptor.forClass(AbonadoAtributoCCDTO.class);
        verify(abonadosAtributosCCService, times(3)).delete(subscriberAttributes.capture());

        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_USER));
        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_PASSWD));
        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE));
    }

    private AbonadosCCDTO createSubscriber(long codAbonado) {
        AbonadosCCDTO subscriber = new AbonadosCCDTO(codAbonado);
        subscriber.setFecBaja(new Date());
        return subscriber;
    }

    @Test
    void shouldUnscriberTVWithSetTopBoxWhenAbonadoHasDateOfDeletion() throws DataRuleException, DataErrorException {
        long codAbonado = 9l;
        String subscriberCode = UUID.randomUUID().toString();

        given(abonadosCCService.getMinimalById(argThat(dto -> dto.getId().longValue() == codAbonado))).willReturn(createSubscriber(codAbonado));
        given(abonadosAtributosCCService.find(argThat(dto -> dto.getAbonado().getId().longValue() == codAbonado)))
                .willReturn(Arrays.asList(new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE), subscriberCode),
                        new AbonadoAtributoCCDTO(new AtributosDTO(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX), UUID.randomUUID().toString())));

        ErrorMQDTO error = listenerPTVZapiUnsubscribe
                .doAction(new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado), new QueueMQDTO()));

        Assertions.assertThat(error).isNull();

        verify(tvAPIService).unsuscribeServices(argThat(ab -> ab.getId().longValue() == codAbonado));

        ArgumentCaptor<AbonadoAtributoCCDTO> subscriberAttributes = ArgumentCaptor.forClass(AbonadoAtributoCCDTO.class);
        verify(abonadosAtributosCCService, times(4)).delete(subscriberAttributes.capture());

        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_USER));
        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_PASSWD));
        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_SUBSCRIBER_CODE));
        Assertions.assertThat(subscriberAttributes.getAllValues())
                .anyMatch(item -> item.getAtributo().getId().equals(Constantes.Atributos.TV.ZAPI_SET_TOP_BOX));
    }

    @Test
    void shouldNOUnscriberWhenAbonadoNoHasDateOfDeletion() throws DataRuleException, DataErrorException {
        long codAbonado = 9l;

        given(abonadosCCService.getMinimalById(argThat(dto -> dto.getId().longValue() == codAbonado))).willReturn(new AbonadosCCDTO(codAbonado));

        ErrorMQDTO error = listenerPTVZapiUnsubscribe
                .doAction(new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado), new QueueMQDTO()));

        Assertions.assertThat(error).isNull();

        verify(tvAPIService, never()).unsuscribeServices(any(AbonadosCCDTO.class));

        verify(abonadosAtributosCCService, never()).delete(any(AbonadoAtributoCCDTO.class));

    }

    @Test
    void shouldGetError() throws DataRuleException, DataErrorException {
        long codAbonado = 9l;

        given(abonadosCCService.getMinimalById(argThat(dto -> dto.getId().longValue() == codAbonado))).willThrow(new DataErrorException("Error"));

        ErrorMQDTO error = listenerPTVZapiUnsubscribe
                .doAction(new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado), new QueueMQDTO()));

        Assertions.assertThat(error).isNotNull();
        Assertions.assertThat(error.getName()).isEqualTo(ListenerPTVZapiUnsubscribe.class.getSimpleName());
        Assertions.assertThat(error.getDetail()).isEqualTo("Error");

        verify(tvAPIService, never()).unsuscribeServices(any(AbonadosCCDTO.class));
        verify(abonadosAtributosCCService, never()).delete(any(AbonadoAtributoCCDTO.class));

    }

}
