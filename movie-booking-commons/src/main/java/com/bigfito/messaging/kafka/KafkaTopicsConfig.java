package com.bigfito.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

import java.util.stream.Stream;

import static com.bigfito.messaging.kafka.KafkaConstants.DEAD_LETTER_SUFFIX;
import static com.bigfito.messaging.kafka.KafkaConstants.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.KafkaConstants.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_RESERVED_TOPIC;

/**
 * Declares every topic of the saga, so any service can start first.
 */
@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaTopicsConfig {

    /** A dead letter is the only copy of a message that still needs review. */
    private static final String KEEP_FOREVER = "-1";

    @Bean
    public NewTopics sagaTopics(KafkaTopicsProperties properties) {
        int partitions = properties.partitions();
        int replicas = properties.replicationFactor();
        // A dead letter keeps its original partition number, so both topics need the same partitions.
        NewTopic[] topics = Stream.of(MOVIE_BOOKING_EVENTS_TOPIC, SEAT_RESERVED_TOPIC, PAYMENT_EVENTS_TOPIC)
                .flatMap(topic -> Stream.of(
                        TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build(),
                        TopicBuilder.name(topic + DEAD_LETTER_SUFFIX).partitions(partitions).replicas(replicas)
                                .config(TopicConfig.RETENTION_MS_CONFIG, KEEP_FOREVER).build()))
                .toArray(NewTopic[]::new);
        return new NewTopics(topics);
    }
}
