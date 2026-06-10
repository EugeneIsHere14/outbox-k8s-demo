package com.demo.flink.function;

import com.demo.flink.dto.OrderStatistics;
import org.apache.flink.streaming.api.functions.windowing.WindowFunction;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Processes windowed statistics, adding window time information.
 */
public class StatisticsWindowFunction implements WindowFunction<OrderStatistics, OrderStatistics, String, TimeWindow> {
    private static final Logger LOG = LoggerFactory.getLogger(StatisticsWindowFunction.class);

    @Override
    public void apply(String key, TimeWindow window, Iterable<OrderStatistics> input, Collector<OrderStatistics> out) {
        // Get the aggregated result (should be single element)
        for (OrderStatistics stats : input) {
            stats.setWindowStart(window.getStart());
            stats.setWindowEnd(window.getEnd());

            LOG.info("Window [{}ms - {}ms] -> Orders: {}, Total: ${}, Avg: ${}",
                    window.getStart(), window.getEnd(),
                    stats.getOrderCount(),
                    String.format("%.2f", stats.getTotalAmount()),
                    String.format("%.2f", stats.getAverageAmount())
            );

            out.collect(stats);
        }
    }
}

