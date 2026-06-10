package com.demo.flink.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.demo.flink.dto.OrderStatistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Serializes OrderStatistics to JSON for Kafka output.
 */
public class OrderStatisticsJsonSerializer {
    private static final Logger LOG = LoggerFactory.getLogger(OrderStatisticsJsonSerializer.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
            .withZone(ZoneId.of("UTC"));

    public static String serialize(OrderStatistics stats) {
        try {
            // Set ISO-8601 timestamp
            stats.setTimestamp(ISO_FORMATTER.format(Instant.now()));
            return objectMapper.writeValueAsString(stats);
        } catch (Exception e) {
            LOG.error("Failed to serialize statistics: {}", stats, e);
            return null;
        }
    }
}
