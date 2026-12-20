package com.tahabellaoui.analyticsservice.config;

import com.tahabellaoui.analyticsservice.events.OperationEvent;
import com.tahabellaoui.analyticsservice.models.AccountStats;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaStreamsDefaultConfiguration;
import org.springframework.kafka.config.KafkaStreamsConfiguration;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.util.Map;

@Configuration
public class KafkaStreamsConfig {

    public static final String OPERATIONS_TOPIC = "bank-operations";
    public static final String ACCOUNT_STATS_STORE = "account-stats-store";

    @Bean(name = KafkaStreamsDefaultConfiguration.DEFAULT_STREAMS_CONFIG_BEAN_NAME)
    KafkaStreamsConfiguration kafkaStreamsConfiguration(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value("${spring.kafka.streams.application-id}") String applicationId) {
        return new KafkaStreamsConfiguration(Map.of(
                StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                StreamsConfig.APPLICATION_ID_CONFIG, applicationId,
                StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class,
                StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, JsonSerde.class));
    }

    @Bean
    public JsonSerde<OperationEvent> operationEventSerde() {
        return new JsonSerde<>(OperationEvent.class);
    }

    @Bean
    public JsonSerde<AccountStats> accountStatsSerde() {
        return new JsonSerde<>(AccountStats.class);
    }

    @Bean
    public KStream<String, AccountStats> accountStatsStream(
            org.apache.kafka.streams.StreamsBuilder builder,
            JsonSerde<OperationEvent> operationEventSerde,
            JsonSerde<AccountStats> accountStatsSerde) {

        return builder.stream(OPERATIONS_TOPIC, Consumed.with(Serdes.String(), operationEventSerde))
                .groupByKey(Grouped.with(Serdes.String(), operationEventSerde))
                .aggregate(
                        AccountStats::new,
                        (accountId, event, stats) -> stats.add(accountId, event),
                        Materialized.<String, AccountStats, KeyValueStore<Bytes, byte[]>>as(ACCOUNT_STATS_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(accountStatsSerde))
                .toStream();
    }
}
