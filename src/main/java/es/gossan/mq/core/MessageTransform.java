package es.gossan.mq.core;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.gossan.common.dto.mq.MessageMQDTO;

public enum MessageTransform {

    instance;

    private static final Logger LOGGER = LogManager.getLogger(MessageTransform.class);
    private ObjectMapper objectMapper;

    public Map<String, Object> toMap(MessageMQDTO message) {
        try {
            return mapper().readValue(message.getMessage(), new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        return null;
    }

    public String toJson(Map<String, Object> valueMap) {
        if (valueMap != null) {
            try {
                return mapper().writeValueAsString(valueMap);
            } catch (Exception e) {
                LOGGER.error(e.getMessage(), e);
            }
        }
        return null;
    }

    private ObjectMapper mapper() {
        if (objectMapper == null) {
            return new ObjectMapper();
        }
        return objectMapper;
    }
}
