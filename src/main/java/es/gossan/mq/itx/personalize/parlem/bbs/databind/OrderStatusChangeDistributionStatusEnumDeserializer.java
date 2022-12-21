package es.gossan.mq.itx.personalize.parlem.bbs.databind;

import java.io.IOException;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import es.gossan.mq.itx.personalize.parlem.bbs.model.OrderStatusChangeDistributionStatusEnum;

public class OrderStatusChangeDistributionStatusEnumDeserializer extends JsonDeserializer<OrderStatusChangeDistributionStatusEnum> {

    @Override
    public OrderStatusChangeDistributionStatusEnum deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        if (StringUtils.isNotBlank(p.getText())) {
            return OrderStatusChangeDistributionStatusEnum.fromValue(Integer.parseInt(p.getText()));
        } else {
            return null;
        }
    }
}
