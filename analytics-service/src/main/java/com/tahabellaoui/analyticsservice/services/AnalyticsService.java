package com.tahabellaoui.analyticsservice.services;

import com.tahabellaoui.analyticsservice.config.KafkaStreamsConfig;
import com.tahabellaoui.analyticsservice.models.AccountStats;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnalyticsService {

    private final StreamsBuilderFactoryBean streamsBuilderFactoryBean;

    public AnalyticsService(StreamsBuilderFactoryBean streamsBuilderFactoryBean) {
        this.streamsBuilderFactoryBean = streamsBuilderFactoryBean;
    }

    public List<AccountStats> getAllStats() {
        ReadOnlyKeyValueStore<String, AccountStats> store = statsStore();
        List<AccountStats> stats = new ArrayList<>();
        try (KeyValueIterator<String, AccountStats> iterator = store.all()) {
            while (iterator.hasNext()) {
                stats.add(iterator.next().value);
            }
        }
        return stats;
    }

    public AccountStats getStats(String accountId) {
        AccountStats stats = statsStore().get(accountId);
        if (stats == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No statistics for account " + accountId);
        }
        return stats;
    }

    private ReadOnlyKeyValueStore<String, AccountStats> statsStore() {
        KafkaStreams kafkaStreams = streamsBuilderFactoryBean.getKafkaStreams();
        if (kafkaStreams == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Kafka Streams is not running yet");
        }
        try {
            return kafkaStreams.store(StoreQueryParameters.fromNameAndType(
                    KafkaStreamsConfig.ACCOUNT_STATS_STORE,
                    QueryableStoreTypes.keyValueStore()));
        } catch (InvalidStateStoreException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Kafka Streams state store is not ready yet", exception);
        }
    }
}
