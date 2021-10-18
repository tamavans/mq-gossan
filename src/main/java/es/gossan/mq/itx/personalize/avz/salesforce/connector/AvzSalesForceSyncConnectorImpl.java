package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.clientes.ClienteCCDTO;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.avanza.SyncAvanzaApi;
import es.gossan.it.salesforce.client.api.avanza.SyncAvanzaApiImpl;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncClienteConDeuda;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzSalesForceSyncConnectorImpl implements AvzSalesForceSyncConnector {

    private static final Logger LOGGER = LogManager.getLogger(AvzSalesForceSyncConnectorImpl.class);

    private SalesforceAuthenticationConnector salesforceAuthenticationConnector;
    private SyncAvanzaApi syncAvanzaApi;

    @Autowired
    public AvzSalesForceSyncConnectorImpl(SalesforceAuthenticationConnector salesforceAuthenticationConnector) {
        this(salesforceAuthenticationConnector, new SyncAvanzaApiImpl());
    }

    public AvzSalesForceSyncConnectorImpl(SalesforceAuthenticationConnector salesforceAuthenticationConnector, SyncAvanzaApi syncMovilAvanzaApi) {
        super();
        this.salesforceAuthenticationConnector = salesforceAuthenticationConnector;
        this.syncAvanzaApi = syncMovilAvanzaApi;
    }

    @Override
    public void syncClienteConDeuda(ClienteCCDTO cliente, double deuda) {
        try {
            TokenDTO token = salesforceAuthenticationConnector.login();
            RequestSyncClienteConDeuda requestSyncClienteConDeuda = getRequestSyncClienteConDeuda(cliente, deuda);
            syncAvanzaApi.clientesConDeuda(token, requestSyncClienteConDeuda);
        } catch (SalesForceDataException | DataErrorException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    private RequestSyncClienteConDeuda getRequestSyncClienteConDeuda(ClienteCCDTO cliente, double deuda) {
        RequestSyncClienteConDeuda requestSyncClienteConDeuda = new RequestSyncClienteConDeuda();
        requestSyncClienteConDeuda.setIdGossan(cliente.getId().toString());
        requestSyncClienteConDeuda.setDeudor(deuda > 0 ? true : false);
        requestSyncClienteConDeuda.setMontoAdeudado(deuda);
        return requestSyncClienteConDeuda;
    }
}
