package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum OrderSubTypeEnum {
    STATUS_CHANGE(1),

    LOGISTIC_CANCELLATION_ERROR(2),

    LOGISTIC_ORDER_CHANGES(3);

    private int value;

    private OrderSubTypeEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }

    public static OrderSubTypeEnum fromValue(int value) {
        for (OrderSubTypeEnum item : OrderSubTypeEnum.values()) {
            if (item.getValue() == value)
                return item;
        }
        return null;
    }
}
