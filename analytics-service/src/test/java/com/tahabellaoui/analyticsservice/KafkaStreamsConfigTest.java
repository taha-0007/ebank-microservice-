package com.tahabellaoui.analyticsservice;

import com.tahabellaoui.analyticsservice.config.KafkaStreamsConfig;
import com.tahabellaoui.analyticsservice.events.OperationEvent;
import com.tahabellaoui.analyticsservice.events.OperationType;
import com.tahabellaoui.analyticsservice.models.AccountStats;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.Topology;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.state.KeyValueStore;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaStreamsConfigTest {

    @Test
    void aggregatesDebitAndCreditOperationsPerAccount() {
        KafkaStreamsConfig config = new KafkaStreamsConfig();
        JsonSerde<OperationEvent> eventSerde = config.operationEventSerde();
        JsonSerde<AccountStats> statsSerde = config.accountStatsSerde();
        org.apache.kafka.streams.StreamsBuilder builder = new org.apache.kafka.streams.StreamsBuilder();
        config.accountStatsStream(builder, eventSerde, statsSerde);
        Topology topology = builder.build();

        Properties properties = new Properties();
        properties.put(StreamsConfig.APPLICATION_ID_CONFIG, "analytics-test");
        properties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");

        try (TopologyTestDriver driver = new TopologyTestDriver(topology, properties)) {
            TestInputTopic<String, OperationEvent> input = driver.createInputTopic(
                    KafkaStreamsConfig.OPERATIONS_TOPIC,
                    Serdes.String().serializer(),
                    eventSerde.serializer());
            LocalDateTime now = LocalDateTime.now();
            input.pipeInput("account-1", new OperationEvent(1L, "account-1",
                    OperationType.DEBIT, new BigDecimal("25.50"), now));
            input.pipeInput("account-1", new OperationEvent(2L, "account-1",
                    OperationType.CREDIT, new BigDecimal("100.00"), now.plusMinutes(1)));

            KeyValueStore<String, AccountStats> store =
                    driver.getKeyValueStore(KafkaStreamsConfig.ACCOUNT_STATS_STORE);
            AccountStats stats = store.get("account-1");

            assertEquals(2, stats.getOperationCount());
            assertEquals(new BigDecimal("25.50"), stats.getTotalDebit());
            assertEquals(new BigDecimal("100.00"), stats.getTotalCredit());
            assertEquals(now.plusMinutes(1), stats.getLastUpdated());
        }
    }
}
