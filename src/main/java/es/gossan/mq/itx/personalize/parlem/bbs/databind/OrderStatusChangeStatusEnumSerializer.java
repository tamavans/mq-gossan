package es.gossan.mq.itx.personalize.parlem.bbs.databind;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChangeStatusEnum;

public class OrderStatusChangeStatusEnumSerializer extends JsonSerializer<OrderStatusChangeStatusEnum> {

    @Override
    public void serialize(OrderStatusChangeStatusEnum value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeString(String.valueOf(value.getValue()));
    }
}
