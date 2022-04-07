package es.gossan.mq.itx.personalize.avz.salesforce.connector;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import es.gossan.common.dto.app.cc.abonados.AbonadosCCDTO;
import es.gossan.common.dto.app.gs.param.FinalParamGSEnum;
import es.gossan.common.dto.app.gs.param.ParamGSDTO;
import es.gossan.common.dto.mail.MailDTO;
import es.gossan.common.utils.UtilsEnum;
import es.gossan.it.salesforce.client.SalesForceDataException;
import es.gossan.it.salesforce.client.api.avanza.SyncMovilAvanzaApi;
import es.gossan.it.salesforce.client.api.avanza.SyncMovilAvanzaApiImpl;
import es.gossan.it.salesforce.client.model.TokenDTO;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncDatePortability;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncNumberPhone;
import es.gossan.it.salesforce.client.model.avanza.RequestSyncPortRejected;
import es.gossan.it.salesforce.client.model.avanza.ResponseSync;
import es.gossan.mq.it.comunication.MailService;
import es.gossan.mq.it.data.exception.DataErrorException;
import es.gossan.mq.it.data.system.GSParamService;
import es.gossan.mq.it.thirdparties.salesforce.connector.SalesforceAuthenticationConnector;

@Component
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
public class AvzSalesForcePhoneSyncConnectorImpl implements AvzSalesForcePhoneSyncConnector {

    private static final String MAIL_VALUE_ERROR = "Error: ";
    private static final String MAIL_VALUE_ABONADO = "Abonado: ";
    private static final Logger LOGGER = LogManager.getLogger(AvzSalesForcePhoneSyncConnectorImpl.class);

    @Autowired
    protected MailService mailService;
    @Autowired
    protected GSParamService gsParamService;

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
            ResponseSync responseSync = syncMovilAvanzaApi.syncNumberPhone(token, requestPhone);

            if (responseSync.getStatus().equalsIgnoreCase("ERROR")) {
                sendMail(subscriber, responseSync.getMsgError());
            }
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
            ResponseSync responseSync = syncMovilAvanzaApi.syncDatePortability(token, requestPhone);

            if (responseSync.getStatus().equalsIgnoreCase("ERROR")) {
                sendMail(subscriber, responseSync.getMsgError());
            }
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

    @Override
    public void syncPortRejected(AbonadosCCDTO subscriber, String detail) {
        try {
            TokenDTO token = salesforceAuthenticationConnector.login();
            RequestSyncPortRejected requestPortRejected = getRequestSyncPortRejected(subscriber, detail);
            ResponseSync responseSync = syncMovilAvanzaApi.syncPortRejected(token, requestPortRejected);

            if (responseSync.getStatus().equalsIgnoreCase("ERROR")) {
                sendMail(subscriber, responseSync.getMsgError());
            }
        } catch (DataErrorException | SalesForceDataException e) {
            LOGGER.error(e.getMessage(), e);
        }

    }

    private RequestSyncPortRejected getRequestSyncPortRejected(AbonadosCCDTO subscriber, String detail) {
        RequestSyncPortRejected requestPortRejected = new RequestSyncPortRejected();
        requestPortRejected.setIdGossan(String.valueOf(subscriber.getId()));
        requestPortRejected.setNumeroLinea(subscriber.getTxtTerminal());
        requestPortRejected.setObservacionesPortabilidad("Portabilidad rechazada" + (StringUtils.isNotBlank(detail) ? " " + detail : ""));
        return requestPortRejected;
    }

    private void sendMail(AbonadosCCDTO abonado, String message) {
        try {
            Optional<ParamGSDTO> email = gsParamService.find(FinalParamGSEnum.MQ_LISTENER_EMAIL_NOTIFICACION);
            if (email.isPresent() && !StringUtils.isBlank(email.get().getValor())) {

                Map<String, Object> values = new HashMap<>();

                if (abonado != null) {
                    values.put(MAIL_VALUE_ABONADO, abonado.getTxtTerminal());
                } else {
                    values.put(MAIL_VALUE_ABONADO, "No disponible");
                }

                values.put(MAIL_VALUE_ERROR, message);

                Map<String, Object> params = new HashMap<>();
                params.put("values", values);
                params.put("title", "Error de provisión en " + this.getClass().getName());

                MailDTO mail = new MailDTO();
                mail.setSubject("Error de provisión en " + this.getClass().getName());
                mail.setMails(Arrays.asList(UtilsEnum.instance.tokenizer(email.get().getValor())));
                mail.setTemplate("notificacion_generico.vm");
                mail.setParamsTemplate(params);

                mailService.send(mail);
            }
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }
}
