package es.gossan.mq.itx.personalize.parlem.bbs.databind;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChangeDistributionStatusEnum;

public class OrderStatusChangeDistributionStatusEnumSerializer extends JsonSerializer<OrderStatusChangeDistributionStatusEnum> {

    @Override
    public void serialize(OrderStatusChangeDistributionStatusEnum value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value != null) {
            gen.writeString(String.valueOf(value.getValue()));
        }
    }
}
