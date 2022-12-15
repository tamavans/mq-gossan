package es.gossan.mq.itx.personalize.parlem.bbs.listeners;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;

import es.gossan.common.dto.mq.MessageMQDTO;
import es.gossan.it.masmovil.externalclient.client.api.SubscriberEsApi;
import es.gossan.it.masmovil.externalclient.client.api.SubscriptionBasicWebApi;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetItemOrderResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriberResponse;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionRequest;
import es.gossan.it.masmovil.externalclient.client.model.GetSubscriptionResponse;
import es.gossan.it.masmovil.externalclient.client.model.LoginResponse;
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
    MasmovilExternalClientAuthenticationConnector masmovilExternalClientAuthenticationConnector;

    @Override
    public ErrorMQDTO doAction(MessageMQDTO message) {
        ErrorMQDTO error = null;

        try {
            LoginResponse loginResponse = masmovilExternalClientAuthenticationConnector.login();

            LOGGER.info(loginResponse);

            SubscriptionBasicWebApi subscriptionBasicWebApi = new SubscriptionBasicWebApi(masmovilExternalClientAuthenticationConnector.getUrl());

            SubscriberEsApi subscriberEsApi = new SubscriberEsApi(masmovilExternalClientAuthenticationConnector.getUrl());

            Notification notification = Serialization.deserializeNotification(message.getMessage());

            LOGGER.info(notification);

            if (notification.getType() == NotificationTypeEnum.ORDER) {
                OrderSubTypeEnum orderSubTypeEnum = OrderSubTypeEnum.fromValue(notification.getSubTypeCode());

                if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_CANCELLATION_ERROR) {

                    OrderLogisticCancellationError orderLogisticCancellationError = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticCancellationError>() {
                            });

                    GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

                    getSubscriptionRequest.setSubscriptionID(orderLogisticCancellationError.getSubscriptionID());
                    getSubscriptionRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriptionResponse getSubscriptionResponse = subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);

                    GetItemOrderRequest getItemOrderRequest = new GetItemOrderRequest();

                    getItemOrderRequest.setOrderTicket(orderLogisticCancellationError.getOrderId());
                    getItemOrderRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetItemOrderResponse getItemOrderResponse = subscriptionBasicWebApi.getItemOrder(getItemOrderRequest);

                    GetSubscriberRequest getSubscriberRequest = new GetSubscriberRequest();

                    getSubscriberRequest.setIdSubscriber(getSubscriptionResponse.getSubscription().getIdSubscriber());
                    getSubscriberRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriberResponse getSubscriberResponse = subscriberEsApi.getSubscriber(getSubscriberRequest);

                    LOGGER.info(orderLogisticCancellationError);
                    LOGGER.info(getSubscriptionResponse);
                    LOGGER.info(getItemOrderResponse);
                    LOGGER.info(getSubscriberResponse);
                } else if (orderSubTypeEnum == OrderSubTypeEnum.LOGISTIC_ORDER_CHANGES) {

                    OrderLogisticOrderChanges orderLogisticOrderChanges = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderLogisticOrderChanges>() {
                            });

                    GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

                    getSubscriptionRequest.setSubscriptionID(orderLogisticOrderChanges.getSubscriptionID());
                    getSubscriptionRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriptionResponse getSubscriptionResponse = subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);

                    GetItemOrderRequest getItemOrderRequest = new GetItemOrderRequest();

                    getItemOrderRequest.setOrderTicket(orderLogisticOrderChanges.getOrderId());
                    getItemOrderRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetItemOrderResponse getItemOrderResponse = subscriptionBasicWebApi.getItemOrder(getItemOrderRequest);

                    GetSubscriberRequest getSubscriberRequest = new GetSubscriberRequest();

                    getSubscriberRequest.setIdSubscriber(getSubscriptionResponse.getSubscription().getIdSubscriber());
                    getSubscriberRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriberResponse getSubscriberResponse = subscriberEsApi.getSubscriber(getSubscriberRequest);

                    LOGGER.info(orderLogisticOrderChanges);
                    LOGGER.info(getSubscriptionResponse);
                    LOGGER.info(getItemOrderResponse);
                    LOGGER.info(getSubscriberResponse);

                } else if (orderSubTypeEnum == OrderSubTypeEnum.STATUS_CHANGE) {

                    OrderStatusChange orderStatusChange = Serialization.deserializeNotificationInfo(notification.getInfo(),
                            new TypeReference<OrderStatusChange>() {
                            });

                    GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

                    getSubscriptionRequest.setSubscriptionID(orderStatusChange.getSubscriptionID());
                    getSubscriptionRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriptionResponse getSubscriptionResponse = subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);

                    GetItemOrderRequest getItemOrderRequest = new GetItemOrderRequest();

                    getItemOrderRequest.setOrderTicket(orderStatusChange.getOrderId());
                    getItemOrderRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetItemOrderResponse getItemOrderResponse = subscriptionBasicWebApi.getItemOrder(getItemOrderRequest);

                    GetSubscriberRequest getSubscriberRequest = new GetSubscriberRequest();

                    getSubscriberRequest.setIdSubscriber(getSubscriptionResponse.getSubscription().getIdSubscriber());
                    getSubscriberRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriberResponse getSubscriberResponse = subscriberEsApi.getSubscriber(getSubscriberRequest);

                    LOGGER.info(orderStatusChange);
                    LOGGER.info(getSubscriptionResponse);
                    LOGGER.info(getItemOrderResponse);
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

                    GetSubscriptionRequest getSubscriptionRequest = new GetSubscriptionRequest();

                    getSubscriptionRequest.setSubscriptionID(subscriptionStatus.getSid());
                    getSubscriptionRequest.setWsSessionId(loginResponse.getWsSessionId());

                    GetSubscriptionResponse getSubscriptionResponse = subscriptionBasicWebApi.getSubscription(getSubscriptionRequest);

                    LOGGER.info(subscriptionStatus);
                    LOGGER.info(getSubscriptionResponse);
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
}
