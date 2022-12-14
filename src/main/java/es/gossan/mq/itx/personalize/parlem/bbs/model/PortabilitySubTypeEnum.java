package es.gossan.mq.itx.personalize.parlem.bbs.model;

public enum PortabilitySubTypeEnum {
    PORT_IN(1),

    PORT_OUT(2),

    CANCELLED(3);

    private int value;

    private PortabilitySubTypeEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }

    public static PortabilitySubTypeEnum fromValue(int value) {
        for (PortabilitySubTypeEnum item : PortabilitySubTypeEnum.values()) {
            if (item.getValue() == value)
                return item;
        }
        return null;
    }
}
