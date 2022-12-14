package es.gossan.mq.itx.personalize.parlem.bbs.databind;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChangeStatusEnum;

public class OrderStatusChangeStatusEnumDeserializer extends JsonDeserializer<OrderStatusChangeStatusEnum> {

    @Override
    public OrderStatusChangeStatusEnum deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        return OrderStatusChangeStatusEnum.fromValue(Integer.parseInt(p.getText()));
    }
}
