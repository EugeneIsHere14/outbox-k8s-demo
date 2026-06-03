package com.demo.flink;

import com.demo.flink.deserializer.OrderEventJsonDeserializer;
import com.demo.flink.dto.OrderEventFlinkDto;
import com.demo.flink.dto.OrderStatistics;
import com.demo.flink.function.OrderStatisticsAggregateFunction;
import com.demo.flink.function.StatisticsWindowFunction;
import com.demo.flink.serializer.OrderStatisticsJsonSerializer;
import org.apache.flink.api.common.eventtime.SerializableTimestampAssigner;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.api.windowing.assigners.TumblingProcessingTimeWindows;
import org.apache.flink.streaming.api.windowing.time.Time;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Objects;

/**
 * Flink job for real-time order analytics.
 *
 * Flow:
 * 1. Consumes order events from Kafka (JSON format)
 * 2. Aggregates statistics in tumbling windows (default: 1 minute)
 * 3. Produces results to order-statistics Kafka topic
 *
 * Usage:
 * java -cp order-analytics.jar com.demo.flink.OrderAnalyticsJob
 *
 * Parameters (optional):
 * --kafka-brokers: Kafka bootstrap servers (default: localhost:9092)
 * --input-topic: Input topic with order events (default: order-events)
 * --output-topic: Output topic for statistics (default: order-statistics)
 * --window-size: Window size in seconds (default: 30)
 * --consumer-group: Kafka consumer group (default: order-analytics)
 */
public class OrderAnalyticsJob {
    private static final Logger LOG = LoggerFactory.getLogger(OrderAnalyticsJob.class);

    private static final String DEFAULT_BROKERS = "localhost:9092";
    private static final String DEFAULT_INPUT_TOPIC = "order-events";
    private static final String DEFAULT_OUTPUT_TOPIC = "order-statistics";
    private static final int DEFAULT_WINDOW_SECONDS = 30;
    private static final String DEFAULT_CONSUMER_GROUP = "order-analytics";

    public static void main(String[] args) throws Exception {
        final StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();

        // Enable event time processing
        env.getConfig().setAutoWatermarkInterval(5000); // 5 seconds

        // Parse parameters
        String kafkaBrokers = getArgument(args, "--kafka-brokers", DEFAULT_BROKERS);
        String inputTopic = getArgument(args, "--input-topic", DEFAULT_INPUT_TOPIC);
        String outputTopic = getArgument(args, "--output-topic", DEFAULT_OUTPUT_TOPIC);
        int windowSeconds = getIntArgument(args, "--window-size", DEFAULT_WINDOW_SECONDS);
        String consumerGroup = getArgument(args, "--consumer-group", DEFAULT_CONSUMER_GROUP);

        LOG.info("Starting Order Analytics Job");
        LOG.info("  Kafka brokers: {}", kafkaBrokers);
        LOG.info("  Input topic: {}", inputTopic);
        LOG.info("  Output topic: {}", outputTopic);
        LOG.info("  Window size: {} seconds", windowSeconds);
        LOG.info("  Consumer group: {}", consumerGroup);

        // Create Kafka source
        KafkaSource<String> kafkaSource = KafkaSource.<String>builder()
                .setBootstrapServers(kafkaBrokers)
                .setTopics(inputTopic)
                .setGroupId(consumerGroup)
                .setStartingOffsets(OffsetsInitializer.latest())
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();

        // Create Kafka sink for output
        KafkaSink<String> kafkaSink = KafkaSink.<String>builder()
                .setBootstrapServers(kafkaBrokers)
                .setRecordSerializer(
                        KafkaRecordSerializationSchema.<String>builder()
                                .setTopic(outputTopic)
                                .setValueSerializationSchema(new SimpleStringSchema())
                                .build()
                )
                .build();

        // Process stream
        DataStream<OrderEventFlinkDto> orderEvents = env
                .fromSource(kafkaSource, WatermarkStrategy.noWatermarks(), "Kafka Source")
                .map(json -> {
                    OrderEventFlinkDto event = OrderEventJsonDeserializer.deserialize(json);
                    if (event == null) {
                        LOG.warn("Skipping invalid JSON: {}", json);
                        return null;
                    }
                    return event;
                })
                .filter(Objects::nonNull)
                .assignTimestampsAndWatermarks(
                        WatermarkStrategy.<OrderEventFlinkDto>forBoundedOutOfOrderness(Duration.ofSeconds(5))
                                .withTimestampAssigner((SerializableTimestampAssigner<OrderEventFlinkDto>) (event, recordTimestamp) -> event.getTimestamp())
                )
                .name("Parse and Watermark Events");

        // Aggregate statistics
        DataStream<OrderStatistics> statistics = orderEvents
                .keyBy(event -> "all") // Single key for global aggregation
                .window(TumblingProcessingTimeWindows.of(Time.seconds(windowSeconds)))
                .aggregate(
                        new OrderStatisticsAggregateFunction(),
                        new StatisticsWindowFunction()
                )
                .name("Aggregate Statistics");

        // Output to Kafka
        statistics
                .map(OrderStatisticsJsonSerializer::serialize)
                .filter(Objects::nonNull)
                .sinkTo(kafkaSink)
                .name("Output to Kafka");

        // Execute job
        env.execute("Order Analytics Job");
    }

    /**
     * Parse string argument from command line.
     */
    private static String getArgument(String[] args, String flag, String defaultValue) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(flag)) {
                return args[i + 1];
            }
        }
        return defaultValue;
    }

    /**
     * Parse integer argument from command line.
     */
    private static int getIntArgument(String[] args, String flag, int defaultValue) {
        String value = getArgument(args, flag, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            LOG.warn("Invalid integer argument for {}: {}, using default: {}", flag, value, defaultValue);
            return defaultValue;
        }
    }
}
