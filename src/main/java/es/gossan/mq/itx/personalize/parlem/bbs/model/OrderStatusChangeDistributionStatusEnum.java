package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum OrderStatusChangeDistributionStatusEnum {
    ASSEMBLING(0),

    READY(1),

    SENT(2),

    DELIVERED(3),

    RETURNED(4),

    MANUAL_PENDING(5);

    private int value;

    private OrderStatusChangeDistributionStatusEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }

    public static OrderStatusChangeDistributionStatusEnum fromValue(int value) {
        for (OrderStatusChangeDistributionStatusEnum item : OrderStatusChangeDistributionStatusEnum.values()) {
            if (item.getValue() == value)
                return item;
        }
        return null;
    }
}
