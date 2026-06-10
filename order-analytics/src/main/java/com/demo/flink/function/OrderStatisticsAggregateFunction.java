package com.demo.flink.function;

import com.demo.flink.dto.OrderEventFlinkDto;
import com.demo.flink.dto.OrderStatistics;
import org.apache.flink.api.common.functions.AggregateFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Aggregates order events over a window.
 * Computes count, total amount, and average amount.
 */
public class OrderStatisticsAggregateFunction implements AggregateFunction<OrderEventFlinkDto, OrderStatistics, OrderStatistics> {
    private static final Logger LOG = LoggerFactory.getLogger(OrderStatisticsAggregateFunction.class);

    /**
     * Create initial accumulator.
     */
    @Override
    public OrderStatistics createAccumulator() {
        return new OrderStatistics(
                0, 0,     // windowStart, windowEnd
                0, 0.0,   // orderCount, totalAmount
                0.0, ""   // averageAmount, timestamp
        );
    }

    /**
     * Add new event to accumulator.
     */
    @Override
    public OrderStatistics add(OrderEventFlinkDto value, OrderStatistics accumulator) {
        if (value == null || value.getAmount() == null) {
            LOG.warn("Received null or invalid event: {}", value);
            return accumulator;
        }

        accumulator.setOrderCount(accumulator.getOrderCount() + 1);
        double newAmount = accumulator.getTotalAmount() + value.getAmount().doubleValue();
        accumulator.setTotalAmount(newAmount);

        // Recalculate average
        accumulator.setAverageAmount(newAmount / accumulator.getOrderCount());

        return accumulator;
    }

    /**
     * Merge accumulators (for distributed aggregation).
     */
    @Override
    public OrderStatistics merge(OrderStatistics acc1, OrderStatistics acc2) {
        long totalCount = acc1.getOrderCount() + acc2.getOrderCount();
        double totalAmount = acc1.getTotalAmount() + acc2.getTotalAmount();

        acc1.setOrderCount(totalCount);
        acc1.setTotalAmount(totalAmount);
        acc1.setAverageAmount(totalCount > 0 ? totalAmount / totalCount : 0.0);

        return acc1;
    }

    /**
     * Extract final result from accumulator.
     */
    @Override
    public OrderStatistics getResult(OrderStatistics accumulator) {
        return accumulator;
    }
}

