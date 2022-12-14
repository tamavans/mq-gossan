package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum SubscriptionSubTypeEnum {
    STATUS(1);

    private int value;

    private SubscriptionSubTypeEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }

    public static SubscriptionSubTypeEnum fromValue(int value) {
        for (SubscriptionSubTypeEnum item : SubscriptionSubTypeEnum.values()) {
            if (item.getValue() == value)
                return item;
        }
        return null;
    }
}
