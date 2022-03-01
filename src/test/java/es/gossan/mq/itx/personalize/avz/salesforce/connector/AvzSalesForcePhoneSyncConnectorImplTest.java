package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.util.Date;
import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.avanza.SyncMovilAvanzaApi;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncDatePortability;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncNumberPhone;
import es.gossan.it.salesforce.client.model.avanza.ResponseSync;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;

@ExtendWith(MockitoExtension.class)
public class AvzSalesForcePhoneSyncConnectorImplTest {

    @InjectMocks
    private AvzSalesForcePhoneSyncConnectorImpl service;

    @Mock
    private SalesforceAuthenticationConnector salesforceAuthenticationConnector;
    @Mock
    private SyncMovilAvanzaApi syncMovilAvanzaApi;
    @Mock
    private GSParamService gsParamService;

    @Test
    void shouldSyncPhoneWithSubscriberHasTxtTerminal() throws DataErrorException, SalesForceDataException {
        ResponseSync responseSync = new ResponseSync();
        responseSync.setStatus("OK");

        given(syncMovilAvanzaApi.syncNumberPhone(argThat(token -> true), any(RequestSyncNumberPhone.class))).willReturn(responseSync);

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setId(1l);
        subscriber.setCliente(new ClienteCCDTO(2l));
        subscriber.setTxtTerminal(UUID.randomUUID().toString());

        service.syncPhoneNumber(subscriber);

        verify(salesforceAuthenticationConnector).login();

        ArgumentCaptor<RequestSyncNumberPhone> requestSyncPhone = ArgumentCaptor.forClass(RequestSyncNumberPhone.class);
        verify(syncMovilAvanzaApi).syncNumberPhone(argThat(token -> true), requestSyncPhone.capture());

        Assertions.assertThat(requestSyncPhone.getValue().getIdGossan()).isNotNull().isEqualTo(String.valueOf(subscriber.getId()));
        Assertions.assertThat(requestSyncPhone.getValue().getNumeroLinea()).isNotNull().isEqualTo(subscriber.getTxtTerminal());
    }

    @Test
    void shouldSyncPortDateWhenSubscrbierHasFecInstall() throws DataErrorException, SalesForceDataException {
        ResponseSync responseSync = new ResponseSync();
        responseSync.setStatus("OK");

        given(syncMovilAvanzaApi.syncDatePortability(argThat(token -> true), any(RequestSyncDatePortability.class))).willReturn(responseSync);

        final AbonadosCCDTO subscriber = new AbonadosCCDTO();
        subscriber.setId(1l);
        subscriber.setCliente(new ClienteCCDTO(2l));
        subscriber.setTxtTerminal(UUID.randomUUID().toString());
        subscriber.setFecInstalacion(new Date());

        service.syncPortDate(subscriber);

        verify(salesforceAuthenticationConnector).login();

        ArgumentCaptor<RequestSyncDatePortability> requestSyncDatePortability = ArgumentCaptor.forClass(RequestSyncDatePortability.class);
        verify(syncMovilAvanzaApi).syncDatePortability(argThat(token -> true), requestSyncDatePortability.capture());

        Assertions.assertThat(requestSyncDatePortability.getValue().getIdGossan()).isNotNull().isEqualTo(String.valueOf(subscriber.getId()));
        Assertions.assertThat(requestSyncDatePortability.getValue().getNumeroLinea()).isNotNull().isEqualTo(subscriber.getTxtTerminal());
        Assertions.assertThat(requestSyncDatePortability.getValue().getFechaActivacionPortabilidad())
                .isEqualTo(subscriber.getFecInstalacion().getTime());

    }
}
