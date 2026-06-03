package com.demo.flink.deserializer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.demo.flink.dto.OrderEventFlinkDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

/**
 * Deserializes JSON order events from Kafka.
 * Handles both raw events and wrapped Debezium events.
 */
public class OrderEventJsonDeserializer {
    private static final Logger LOG = LoggerFactory.getLogger(OrderEventJsonDeserializer.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static OrderEventFlinkDto deserialize(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);

            // Handle Debezium wrapped event
            JsonNode eventNode = (root.hasNonNull("payload") && root.get("payload").isObject())
                    ? root.get("payload")
                    : root;

            OrderEventFlinkDto event = new OrderEventFlinkDto();
            event.setEventId(getStringField(eventNode, "event_id", "eventId"));
            event.setEventType(getStringField(eventNode, "event_type", "eventType"));
            event.setOrderId(getLongField(eventNode, "order_id", "orderId"));
            event.setCustomerName(getStringField(eventNode, "customer_name", "customerName"));

            String amountStr = getStringField(eventNode, "amount", "amount");
            event.setAmount(amountStr != null ? new BigDecimal(amountStr) : BigDecimal.ZERO);

            event.setStatus(getStringField(eventNode, "status", "status"));
            event.setTimestamp(System.currentTimeMillis()); // Use current time for watermarking

            return event;
        } catch (JsonProcessingException e) {
            LOG.error("Failed to deserialize JSON event: {}", json, e);
            return null;
        }
    }

    private static String getStringField(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            if (node.hasNonNull(fieldName)) {
                return node.get(fieldName).asText();
            }
        }
        return null;
    }

    private static Long getLongField(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            if (node.hasNonNull(fieldName)) {
                return node.get(fieldName).asLong();
            }
        }
        return null;
    }
}
