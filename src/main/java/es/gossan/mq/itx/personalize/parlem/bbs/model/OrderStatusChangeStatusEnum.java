package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum OrderStatusChangeStatusEnum {
    OPEN(0),

    CONFIRMED(1),

    CHECKING(2),

    PENDING_VERIFICATION(3),

    VERIFIED(3),

    PROCESSING(5),

    CLOSED(6),

    CANCELLED(7),

    FAILED(8);

    private int value;

    private OrderStatusChangeStatusEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }

    public static OrderStatusChangeStatusEnum fromValue(int value) {
        for (OrderStatusChangeStatusEnum item : OrderStatusChangeStatusEnum.values()) {
            if (item.getValue() == value)
                return item;
        }
        return null;
    }
}
