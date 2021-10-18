package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.avanza.SyncMovilAvanzaApi;
import es.gossan.it.salesforce.client.api.avanza.SyncMovilAvanzaApiImpl;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncDatePortability;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncNumberPhone;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzSalesForcePhoneSyncConnectorImpl implements AvzSalesForcePhoneSyncConnector {

    private static final Logger LOGGER = LogManager.getLogger(AvzSalesForcePhoneSyncConnectorImpl.class);

    private SalesforceAuthenticationConnector salesforceAuthenticationConnector;
    private SyncMovilAvanzaApi syncMovilAvanzaApi;

    @Autowired
    public AvzSalesForcePhoneSyncConnectorImpl(SalesforceAuthenticationConnector salesforceAuthenticationConnector) {
        this(salesforceAuthenticationConnector, new SyncMovilAvanzaApiImpl());
    }

    public AvzSalesForcePhoneSyncConnectorImpl(SalesforceAuthenticationConnector salesforceAuthenticationConnector,
            SyncMovilAvanzaApi syncMovilAvanzaApi) {
        super();
        this.salesforceAuthenticationConnector = salesforceAuthenticationConnector;
        this.syncMovilAvanzaApi = syncMovilAvanzaApi;
    }

    @Override
    public void syncPhoneNumber(AbonadosCCDTO subscriber) {
        try {
            TokenDTO token = salesforceAuthenticationConnector.login();
            RequestSyncNumberPhone requestPhone = getRequestSyncPhoneFromSubscriber(subscriber);
            syncMovilAvanzaApi.syncNumberPhone(token, requestPhone);
        } catch (SalesForceDataException | DataErrorException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    private RequestSyncNumberPhone getRequestSyncPhoneFromSubscriber(AbonadosCCDTO subscriber) {
        return new RequestSyncNumberPhone(String.valueOf(subscriber.getId()), subscriber.getTxtTerminal());
    }

    @Override
    public void syncPortDate(AbonadosCCDTO subscriber) {
        try {
            TokenDTO token = salesforceAuthenticationConnector.login();
            RequestSyncDatePortability requestPhone = getRequestSyncDatePortabilityFromSubscriber(subscriber);
            syncMovilAvanzaApi.syncDatePortability(token, requestPhone);
        } catch (SalesForceDataException | DataErrorException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    private RequestSyncDatePortability getRequestSyncDatePortabilityFromSubscriber(AbonadosCCDTO subscriber) {
        RequestSyncDatePortability requestPortDate = new RequestSyncDatePortability();
        requestPortDate.setFechaActivacionPortabilidad(subscriber.getFecInstalacion().getTime());
        requestPortDate.setIdGossan(String.valueOf(subscriber.getId()));
        requestPortDate.setNumeroLinea(subscriber.getTxtTerminal());
        return requestPortDate;
    }

}
