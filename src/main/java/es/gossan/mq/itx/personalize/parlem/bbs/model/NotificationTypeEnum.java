package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum NotificationTypeEnum {
    PORTABILITY("Portability"),

    TOPUP("Topup"),

    ORDER("Order"),

    SUBSCRIPTION("Subscription");

    private String value;

    private NotificationTypeEnum(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

    public static NotificationTypeEnum fromValue(String value) {
        for (NotificationTypeEnum item : NotificationTypeEnum.values()) {
            if (item.getValue().equalsIgnoreCase(value))
                return item;
        }
        return null;
    }
}
