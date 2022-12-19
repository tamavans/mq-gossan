package es.gossan.mq.itx.personalize.parlem.bbs.listeners;

import java.util.Calendar;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.it.masmovil.externalclient.client.ApiException;
import es.gossan.it.masmovil.externalclient.client.api.SubscriberEsApi;
import es.gossan.it.masmovil.externalclient.client.api.SubscriptionBasicWebApi;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionResponse;
import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
import es.gossan.it.masmovil.externalclient.client.model.SearchSubscriptionPkgiRequest;
import es.gossan.it.masmovil.externalclient.client.model.SearchSubscriptionPkgiResponse;
import es.gossan.mq.app.error.ErrorMQBuilder;
import es.gossan.mq.app.error.ErrorMQDTO;
import es.gossan.mq.core.ActionListener;
import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.it.thirdparties.masmovil.external.client.connector.MasmovilExternalClientAuthenticationConnector;
import es.gossan.mq.itx.personalize.parlem.bbs.databind.Serialization;
import es.gossan.mq.itx.personalize.parlem.bbs.model.Notification;
import es.gossan.mq.itx.personalize.parlem.bbs.model.NotificationTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderLogisticCancellationError;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderLogisticOrderChanges;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChange;
import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderSubTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityCancelled;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityPortIn;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilityPortOut;
import es.gossan.mq.itx.personalize.parlem.bbs.model.PortabilitySubTypeEnum;
import es.gossan.mq.itx.personalize.parlem.bbs.model.SubscriptionStatus;
import es.gossan.mq.itx.personalize.parlem.bbs.model.SubscriptionSubTypeEnum;

@Component("listenerBbsNotificationsParlem")
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class ListenerBbsNotificationsParlem implements ActionListener {

    private static final String ERROR_SUB_TYPE_CODE_NO_VALIDO = "SubTypeCode no válido";

    private static final Logger LOGGER = LogManager.getLogger(ListenerBbsNotificationsParlem.class);

    @Autowired
    private MasmovilExternalClientAuthenticationConnector masmovilExternalClientAuthenticationConnector;

    private SubscriptionBasicWebApi subscriptionBasicWebApi;
    private SubscriberEsApi subscriberEsApi;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            LoginResponse loginResponse = masmovilExternalClientAuthenticationConnector.login();

            LOGGER.info(loginResponse);

            subscriptionBasicWebApi = new SubscriptionBasicWebApi(masmovilExternalClientAuthenticationConnector.getUrl());
            subscriberEsApi = new SubscriberEsApi(masmovilExternalClientAuthenticationConnector.getUrl());

            Notification notification = Serialization.deserializeNotification(message.getMessage());

            LOGGER.info(notification);

            if (notification.getType() == NotificationTypeEnum.ORDER) {
                OrderSubTypeEnum orderSubTypeEnum = OrderSubTypeEnum.fromValue(notification.getSubTypeCode());

                if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_CANCELLATION_ERROR) {

                    OrderLogisticCancellationError orderLogisticCancellationError = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticCancellationError>() {
                            });

                    GetItemOrderResponse getItemOrderResponse = getItemOrder(loginResponse.getWsSessionId(),
                            orderLogisticCancellationError.getOrderId());

                    GetSubscriptionResponse getSubscriptionResponse = getSubscription(loginResponse.getWsSessionId(),
                            orderLogisticCancellationError.getSubscriptionID());

                    SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse = searchSubscriptionPkgiResponse(loginResponse.getWsSessionId(),
                            orderLogisticCancellationError.getSubscriptionID());

                    GetSubscriberResponse getSubscriberResponse = getSubscriber(loginResponse.getWsSessionId(),
                            getSubscriptionResponse.getSubscription().getIdSubscriber());

                    LOGGER.info(orderLogisticCancellationError);
                    LOGGER.info(getItemOrderResponse);
                    LOGGER.info(searchSubscriptionPkgiResponse);
                    LOGGER.info(getSubscriberResponse);

                } else if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_ORDER_CHANGES) {

                    OrderLogisticOrderChanges orderLogisticOrderChanges = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticOrderChanges>() {
                            });

                    GetItemOrderResponse getItemOrderResponse = getItemOrder(loginResponse.getWsSessionId(), orderLogisticOrderChanges.getOrderId());

                    GetSubscriptionResponse getSubscriptionResponse = getSubscription(loginResponse.getWsSessionId(),
                            orderLogisticOrderChanges.getSubscriptionID());

                    SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse = searchSubscriptionPkgiResponse(loginResponse.getWsSessionId(),
                            orderLogisticOrderChanges.getSubscriptionID());

                    GetSubscriberResponse getSubscriberResponse = getSubscriber(loginResponse.getWsSessionId(),
                            getSubscriptionResponse.getSubscription().getIdSubscriber());

                    LOGGER.info(orderLogisticOrderChanges);
                    LOGGER.info(getItemOrderResponse);
                    LOGGER.info(searchSubscriptionPkgiResponse);
                    LOGGER.info(getSubscriberResponse);

                } else if (orderSubTypeEnum == OrderSubTypeEnum.STATUS_CHANGE) {

                    OrderStatusChange orderStatusChange = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderStatusChange>() {
                            });

                    GetItemOrderResponse getItemOrderResponse = getItemOrder(loginResponse.getWsSessionId(), orderStatusChange.getOrderId());

                    GetSubscriptionResponse getSubscriptionResponse = getSubscription(loginResponse.getWsSessionId(),
                            orderStatusChange.getSubscriptionID());

                    SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse = searchSubscriptionPkgiResponse(loginResponse.getWsSessionId(),
                            orderStatusChange.getSubscriptionID());

                    GetSubscriberResponse getSubscriberResponse = getSubscriber(loginResponse.getWsSessionId(),
                            getSubscriptionResponse.getSubscription().getIdSubscriber());

                    LOGGER.info(orderStatusChange);
                    LOGGER.info(getItemOrderResponse);
                    LOGGER.info(searchSubscriptionPkgiResponse);
                    LOGGER.info(getSubscriberResponse);
                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else if (notification.getType() == NotificationTypeEnum.PORTABILITY) {
                PortabilitySubTypeEnum portabilitySubTypeEnum = PortabilitySubTypeEnum.fromValue(notification.getSubTypeCode());

                if (portabilitySubTypeEnum == PortabilitySubTypeEnum.CANCELLED) {
                    PortabilityCancelled portabilityCancelled = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityCancelled>() {
                            });

                    LOGGER.info(portabilityCancelled);
                } else if (portabilitySubTypeEnum == PortabilitySubTypeEnum.PORT_IN) {
                    PortabilityPortIn portabilityPortIn = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityPortIn>() {
                            });

                    LOGGER.info(portabilityPortIn);
                } else if (portabilitySubTypeEnum == PortabilitySubTypeEnum.PORT_OUT) {
                    PortabilityPortOut portabilityPortOut = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<PortabilityPortOut>() {
                            });

                    LOGGER.info(portabilityPortOut);
                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else if (notification.getType() == NotificationTypeEnum.SUBSCRIPTION) {
                SubscriptionSubTypeEnum subscriptionSubTypeEnum = SubscriptionSubTypeEnum.fromValue(notification.getSubTypeCode());

                if (subscriptionSubTypeEnum == SubscriptionSubTypeEnum.STATUS) {
                    SubscriptionStatus subscriptionStatus = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<SubscriptionStatus>() {
                            });

                    GetSubscriptionResponse getSubscriptionResponse = getSubscription(loginResponse.getWsSessionId(), subscriptionStatus.getSid());

                    SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse = searchSubscriptionPkgiResponse(loginResponse.getWsSessionId(),
                            subscriptionStatus.getSid());

                    GetSubscriberResponse getSubscriberResponse = getSubscriber(loginResponse.getWsSessionId(),
                            getSubscriptionResponse.getSubscription().getIdSubscriber());

                    LOGGER.info(subscriptionStatus);
                    LOGGER.info(getSubscriptionResponse);
                    LOGGER.info(searchSubscriptionPkgiResponse);
                    LOGGER.info(getSubscriberResponse);
                } else {
                    throw new RuleBusinessException(ERROR_SUB_TYPE_CODE_NO_VALIDO);
                }
            } else {
                throw new RuleBusinessException("Type no válido");
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
            error = ErrorMQBuilder.create.from(this.getClass(), ex);
        }

        return error;
    }

    private SearchSubscriptionPkgiResponse searchSubscriptionPkgiResponse(String wsSessionId, String subscriptionID) throws ApiException {
        SearchSubscriptionPkgiRequest searchSubscriptionPkgiRequest = new SearchSubscriptionPkgiRequest();

        searchSubscriptionPkgiRequest.setSubscriptionID(subscriptionID);
        searchSubscriptionPkgiRequest.setWsSessionId(wsSessionId);
        searchSubscriptionPkgiRequest.setPage(1);
        searchSubscriptionPkgiRequest.setEntriesPerPage(100);

        Calendar calendar = Calendar.getInstance();
        calendar.set(2000, 0, 1, 0, 0, 0);

        searchSubscriptionPkgiRequest.setContractStartDate(calendar.getTime());

        calendar = Calendar.getInstance();
        calendar.set(4000, 0, 1, 0, 0, 0);

        searchSubscriptionPkgiRequest.setContractEndDate(calendar.getTime());

        return subscriptionBasicWebApi.searchSubscriptionPkgiResponseProcess(searchSubscriptionPkgiRequest);
    }

    private GetSubscriberResponse getSubscriber(String wsSessionId, String idSubscriber) throws ApiException {
        GetSubscriberRequest getSubscriberRequest = new GetSubscriberRequest();

        getSubscriberRequest.setIdSubscriber(idSubscriber);
        getSubscriberRequest.setWsSessionId(wsSessionId);

        return subscriberEsApi.getSubscriber(getSubscriberRequest);
    }

    private GetSubscriptionResponse getSubscription(String wsSessionId, String subscriptionID) throws ApiException {
        GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

        getSubscriptionRequest.setSubscriptionID(subscriptionID);
        getSubscriptionRequest.setWsSessionId(wsSessionId);

        return subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);
    }

    private GetItemOrderResponse getItemOrder(String wsSessionId, Long orderTicket) throws ApiException {
        GetItemOrderRequest getItemOrderRequest = new GetItemOrderRequest();

        getItemOrderRequest.setOrderTicket(orderTicket);
        getItemOrderRequest.setWsSessionId(wsSessionId);

        return subscriptionBasicWebApi.getItemOrder(getItemOrderRequest);
    }
}
