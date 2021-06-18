package es.gossan.mq.it.thirdparties.atenea.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.BDDMockito;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.ge.ProductoGEDTO;
import es.gossan.common.dto.app.mk.comercial.PaquetesMKDTO;
import es.gossan.common.dto.mq.ConstantesMQ;
import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.common.dto.mq.QueueMQDTO;
import es.gossan.common.utils.Constantes;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.it.data.cc.AbonadosCCService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.exception.DataRuleException;
import es.gossan.mq.it.data.mk.PaqueteMKService;
import es.gossan.mq.it.thirdparties.atenea.connector.AteneaConnector;
import es.gossan.mq.it.thirdparties.atenea.factory.AteneaFactory;

@ExtendWith(MockitoExtension.class)
public class ListenerDismissAteneaSubscriberTest {

    private static final String MSISDN = "666777888";
    @InjectMocks
    private ListenerDismissAteneaSubscriber listenerDismissAteneaSubscriber;
    @Mock
    private AbonadosCCService abonadosCCService;
    @Mock
    private PaqueteMKService paqueteMKService;
    @Mock
    private AteneaConnector ateneaConnector;
    @Mock
    private AteneaFactory ateneaFactory;

    @Test
    void shouldGetErrorWhenSubscriberNotFound() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(null);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNotNull();
        Assertions.assertThat(error.getDetail()).isNotNull().containsIgnoringCase("No existe");
    }

    @Test
    void shouldNOActionWhenDismissDateIsEmpty() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setTxtTerminal(MSISDN);

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());
        Mockito.verify(paqueteMKService, Mockito.never()).findById(any(PaquetesMKDTO.class));

    }

    @Test
    void shouldNOActionWhenDismissSubscriberNoPhone() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setFecBaja(new Date());
        abonado.setTxtTerminal(UUID.randomUUID().toString());

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());
        Mockito.verify(paqueteMKService, Mockito.never()).findById(any(PaquetesMKDTO.class));
    }

    @Test
    void shouldNoActionWhenDismissSubscriberNoPackage() throws DataRuleException, DataErrorException {
        // given
        final long codAbonado = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(codAbonado);
        abonado.setFecBaja(new Date());
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(null);

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, codAbonado),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(codAbonado)))).willReturn(abonado);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());

    }

    @Test
    void shouldNoActionWhenDismissSubscriberPackageIsNotValidProduct() throws DataRuleException, DataErrorException {
        // given
        final long subscriberId = 1000l;
        final long productId = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(subscriberId);
        abonado.setFecBaja(new Date());
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(new PaquetesMKDTO(productId));

        final PaquetesMKDTO packageSubscriber = new PaquetesMKDTO(productId);
        packageSubscriber.setProducto(new ProductoGEDTO(-1l));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, subscriberId),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(subscriberId)))).willReturn(abonado);

        BDDMockito.given(paqueteMKService.findById(argThat(pk -> pk.getId().equals(productId)))).willReturn(packageSubscriber);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());

    }

    @Test
    void shouldNoActionWhenDismissSubscriberFatherDateEqual() throws DataRuleException, DataErrorException {
        // given
        final long subscriberId = 1000l;
        final long subscriberFatherId = 900l;
        final long productId = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(subscriberId);
        abonado.setFecBaja(new Date());
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(new PaquetesMKDTO(productId));
        abonado.setCodAbonadoPadre(subscriberFatherId);

        final AbonadosCCDTO father = new AbonadosCCDTO(subscriberFatherId);
        father.setFecBaja(abonado.getFecBaja());

        final PaquetesMKDTO packageSubscriber = new PaquetesMKDTO(productId);
        packageSubscriber.setProducto(new ProductoGEDTO(Constantes.Product.ATENEA_MOVIL));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, subscriberId),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(any(AbonadosCCDTO.class))).will(invocation -> {
            AbonadosCCDTO findSubscriber = invocation.getArgument(0);
            if (findSubscriber.getId().equals(subscriberFatherId)) {
                return father;
            } else if (findSubscriber.getId().equals(subscriberId)) {
                return abonado;
            }
            return null;
        });

        BDDMockito.given(paqueteMKService.findById(argThat(pk -> pk.getId().equals(productId)))).willReturn(packageSubscriber);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());

    }

    @Test
    void shouldNoActionWhenDismissSubscriberFatherDatePrevius() throws DataRuleException, DataErrorException {
        // given
        final long subscriberId = 1000l;
        final long subscriberFatherId = 900l;
        final long productId = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(subscriberId);
        abonado.setFecBaja(new Date());
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(new PaquetesMKDTO(productId));
        abonado.setCodAbonadoPadre(subscriberFatherId);

        final AbonadosCCDTO father = new AbonadosCCDTO(subscriberFatherId);
        father.setFecBaja(java.util.Date.from(LocalDate.now().minusDays(1).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));

        final PaquetesMKDTO packageSubscriber = new PaquetesMKDTO(productId);
        packageSubscriber.setProducto(new ProductoGEDTO(Constantes.Product.ATENEA_MOVIL));

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, subscriberId),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(any(AbonadosCCDTO.class))).will(invocation -> {
            AbonadosCCDTO findSubscriber = invocation.getArgument(0);
            if (findSubscriber.getId().equals(subscriberFatherId)) {
                return father;
            } else if (findSubscriber.getId().equals(subscriberId)) {
                return abonado;
            }
            return null;
        });

        BDDMockito.given(paqueteMKService.findById(argThat(pk -> pk.getId().equals(productId)))).willReturn(packageSubscriber);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaFactory, Mockito.never()).getConnector(any());

    }

    @Test
    void shouldDismissWhenDismissSubscriberFatherDateIsPost() throws DataRuleException, DataErrorException {
        // given
        final long subscriberId = 1000l;
        final long subscriberFatherId = 900l;
        final long productId = 1000l;

        final AbonadosCCDTO abonado = new AbonadosCCDTO(subscriberId);
        abonado.setFecBaja(java.util.Date.from(LocalDate.now().minusDays(1).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(new PaquetesMKDTO(productId));
        final PaquetesMKDTO packageSubscriber = new PaquetesMKDTO(productId);
        packageSubscriber.setProducto(new ProductoGEDTO(Constantes.Product.ATENEA_MOVIL));

        final AbonadosCCDTO father = new AbonadosCCDTO(subscriberFatherId);
        father.setFecBaja(new Date());

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, subscriberId),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        BDDMockito.given(abonadosCCService.getMinimalById(any(AbonadosCCDTO.class))).will(invocation -> {
            AbonadosCCDTO findSubscriber = invocation.getArgument(0);
            if (findSubscriber.getId().equals(subscriberFatherId)) {
                return father;
            } else if (findSubscriber.getId().equals(subscriberId)) {
                return abonado;
            }
            return null;
        });

        BDDMockito.given(paqueteMKService.findById(argThat(pk -> pk.getId().equals(productId)))).willReturn(packageSubscriber);
        BDDMockito.given(ateneaFactory.getConnector(any())).willReturn(ateneaConnector);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();
        Mockito.verify(ateneaConnector, Mockito.only()).dismissSubscriber(any(AbonadosCCDTO.class));

    }

    @Test
    void shouldDismissAllWhenHasChilds() throws DataRuleException, DataErrorException {
        // given
        final long subscriberId = 1000l;
        final long subscriberChildId = 1001l;
        final long productId = 100l;

        final MessageMQDTO message = new MessageMQDTO(String.format("{\"%s\": %d}", ConstantesMQ.AttributesJSON.COD_ABONADO, subscriberId),
                new QueueMQDTO(ConstantesMQ.Queues.BAJA_ABONADO));

        final AbonadosCCDTO abonado = new AbonadosCCDTO(subscriberId);
        abonado.setFecBaja(java.util.Date.from(LocalDate.now().minusDays(1).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        abonado.setTxtTerminal(MSISDN);
        abonado.setPaquete(new PaquetesMKDTO(productId));

        final PaquetesMKDTO packageSubscriber = new PaquetesMKDTO(productId);
        packageSubscriber.setProducto(new ProductoGEDTO(Constantes.Product.ATENEA_MOVIL));

        BDDMockito.given(abonadosCCService.getMinimalById(argThat(ab -> ab.getId().equals(subscriberId)))).willReturn(abonado);

        BDDMockito.given(paqueteMKService.findById(argThat(pk -> pk.getId().equals(productId)))).willReturn(packageSubscriber);

        BDDMockito.given(ateneaFactory.getConnector(any())).willReturn(ateneaConnector);

        // when
        ErrorMQDTO error = listenerDismissAteneaSubscriber.doAction(message);

        // then
        Assertions.assertThat(error).isNull();

        Mockito.verify(abonadosCCService, Mockito.never()).getMinimalByFather(argThat(ab -> ab == subscriberId));

        ArgumentCaptor<AbonadosCCDTO> captorAteneaSubscriber = ArgumentCaptor.forClass(AbonadosCCDTO.class);
        Mockito.verify(ateneaConnector, Mockito.only()).dismissSubscriber(captorAteneaSubscriber.capture());

        AbonadosCCDTO ateneaSubscriber = captorAteneaSubscriber.getValue();
        Assertions.assertThat(ateneaSubscriber).isNotNull();

    }
}
