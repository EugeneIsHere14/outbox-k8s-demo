package com.demo.flink.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Statistics aggregated over a time window.
 * Emitted to order-statistics Kafka topic.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatistics implements Serializable {
    private static final long serialVersionUID = 1L;

    private long windowStart;      // window start timestamp
    private long windowEnd;        // window end timestamp
    private long orderCount;       // total number of orders in window
    private double totalAmount;    // sum of all order amounts
    private double averageAmount;  // average order amount
    private String timestamp;      // ISO-8601 timestamp
}
