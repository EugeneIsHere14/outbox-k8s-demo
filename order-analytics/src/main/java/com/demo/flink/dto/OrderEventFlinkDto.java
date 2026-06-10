package com.demo.flink.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Simplified order event for Flink processing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderEventFlinkDto implements Serializable {
    private static final long serialVersionUID = 1L;

    private String eventId;
    private String eventType;      // ORDER_CREATED, etc
    private Long orderId;
    private String customerName;
    private BigDecimal amount;
    private String status;
    private long timestamp;        // event timestamp for windowing
}
