package es.gossan.mq.itx.personalize.parlem.bbs.databind;

import java.text.ParseException;
import java.text.SimpleDateFormat;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.mq.core.exceptions.RuleBusinessException;
import es.gossan.mq.itx.personalize.parlem.bbs.model.Notification;
import es.gossan.mq.itx.personalize.parlem.bbs.model.NotificationTypeEnum;

public class Serialization {
    private static final String NOTIFICATION_DATE_TIME_PATTERN = "yyyyMMdd'T'HHmmss";
    private static final String NOTIFICATION_CHART_SPLIT = ";";

    private static final int INDEX_DATE_TIME = 0;
    private static final int INDEX_VERSION = 1;
    private static final int INDEX_SEQUENCE = 2;
    private static final int INDEX_TYPE = 3;
    private static final int INDEX_SUB_TYPE_CODE = 4;
    private static final int INDEX_INFO = 5;
    private static final int INDEX_CODE_EXECUTION = 5;

    private static ObjectMapper objectMapper;

    private Serialization() {

    }

    public static <T> T deserializeNotificationInfo(String notificationInfo, TypeReference<T> typeReference)
            throws JsonProcessingException, RuleBusinessException {
        if (StringUtils.isBlank(notificationInfo)) {
            throw new RuleBusinessException("NotificationInfo es obligatorio");
        }

        if (typeReference == null) {
            throw new RuleBusinessException("TypeReference es obligatorio");
        }

        if (objectMapper == null) {
            objectMapper = new ObjectMapper();
            objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        }

        // Transformo el notificationInfo en un JSON
        notificationInfo = "{\"" + notificationInfo.replace("=", "\":\"").replace(",", "\",\"") + "\"}";
        return objectMapper.readValue(notificationInfo, typeReference);
    }

    public static Notification deserializeNotification(String notification) throws RuleBusinessException, ParseException {

        if (StringUtils.isBlank(notification)) {
            throw new RuleBusinessException("Notification es obligatorio");
        }

        String[] split = notification.split(NOTIFICATION_CHART_SPLIT);

        Notification notificationObject = new Notification();

        notificationObject.setDateTime(new SimpleDateFormat(NOTIFICATION_DATE_TIME_PATTERN).parse(split[INDEX_DATE_TIME]));
        notificationObject.setVersion(Integer.parseInt(split[INDEX_VERSION]));
        notificationObject.setSequence(Long.parseLong(split[INDEX_SEQUENCE]));
        notificationObject.setType(NotificationTypeEnum.fromValue(split[INDEX_TYPE]));
        notificationObject.setSubTypeCode(Integer.parseInt(split[INDEX_SUB_TYPE_CODE]));
        notificationObject.setInfo(split[INDEX_INFO]);

        try {
            notificationObject.setCodExecution(Integer.parseInt(split[INDEX_CODE_EXECUTION]));
        } catch (Exception e) {
            notificationObject.setCodExecution(1);
        }

        return notificationObject;
    }

    public static String serializeNotification(Notification notification) throws RuleBusinessException {
        if (notification == null) {
            throw new RuleBusinessException("Notification es obligatorio");
        }

        StringBuilder notificationSB = new StringBuilder();

        notificationSB.append(new SimpleDateFormat(NOTIFICATION_DATE_TIME_PATTERN).format(notification.getDateTime()));
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(String.format("%03d", notification.getVersion()));
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(String.format("%013d", notification.getSequence()));
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(notification.getType().getValue());
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(String.format("%03d", notification.getSubTypeCode()));
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(notification.getInfo());
        notificationSB.append(NOTIFICATION_CHART_SPLIT).append(notification.getCodExecution());

        return notificationSB.toString();
    }
}