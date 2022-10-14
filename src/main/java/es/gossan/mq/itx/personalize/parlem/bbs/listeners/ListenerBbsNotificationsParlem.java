package es.gossan.mq.itx.personalize.parlem.bbs.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.it.masmovil.externalclient.client.api.InventoryApi;
import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
import es.gossan.it.masmovil.externalclient.client.model.SearchPackagesRequest;
import es.gossan.it.masmovil.externalclient.client.model.SearchPackagesResponse;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.it.thirdparties.masmovil.external.client.connector.MasmovilExternalClientAuthenticationConnector;

@Component("listenerBbsNotificationsParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBbsNotificationsParlem implements ActionListener {

    private static final Logger LOGGER = LogManager.getLogger(ListenerBbsNotificationsParlem.class);

    @Autowired
    MasmovilExternalClientAuthenticationConnector masmovilExternalClientAuthenticationConnector;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            LoginResponse loginResponse = masmovilExternalClientAuthenticationConnector.login();

            InventoryApi inventoryApi = new InventoryApi(masmovilExternalClientAuthenticationConnector.getUrl());

            SearchPackagesRequest searchPackagesRequest = new SearchPackagesRequest();

            searchPackagesRequest.setWsSessionId(loginResponse.getWsSessionId());
            searchPackagesRequest.setEntriesPerPage("100");
            searchPackagesRequest.setPage("1");

            SearchPackagesResponse searchPackagesResponse = inventoryApi.searchPackages(searchPackagesRequest);

            System.out.println(searchPackagesResponse);
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }
}
