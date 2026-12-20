package com.tahabellaoui.ebankservice.config;

import com.tahabellaoui.ebankservice.events.OperationEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Bean
    ProducerFactory<String, OperationEvent> operationProducerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        JsonSerializer<OperationEvent> valueSerializer = new JsonSerializer<>();
        valueSerializer.setAddTypeInfo(false);
        return new DefaultKafkaProducerFactory<>(
                Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers),
                new StringSerializer(),
                valueSerializer);
    }

    @Bean
    KafkaTemplate<String, OperationEvent> operationKafkaTemplate(
            ProducerFactory<String, OperationEvent> operationProducerFactory) {
        return new KafkaTemplate<>(operationProducerFactory);
    }
}
