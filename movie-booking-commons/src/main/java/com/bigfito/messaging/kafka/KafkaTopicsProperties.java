package com.bigfito.messaging.kafka;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Size of the topics of the saga. The service does not start with invalid values.
 */
@Validated
@ConfigurationProperties("app.kafka")
public record KafkaTopicsProperties(@Positive int partitions, @Positive int replicationFactor) {
}
