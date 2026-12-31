package com.bigfito.messaging;

import com.bigfito.messaging.kafka.KafkaErrorHandlingConfig;
import com.bigfito.messaging.kafka.KafkaTopicsConfig;
import com.bigfito.messaging.kafka.KafkaValidationConfig;
import com.bigfito.messaging.outbox.OutboxPublisher;
import com.bigfito.messaging.outbox.OutboxRelay;
import com.bigfito.messaging.outbox.SchedulingConfig;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Adds the outbox and the Kafka settings to every service that depends on this module. The services only scan
 * their own package, so a new shared bean must be listed here.
 * <p>
 * {@code @AutoConfigurationPackage} lets JPA find the outbox entity and its repository. It must run before the
 * repositories are created.
 */
@AutoConfiguration(before = DataJpaRepositoriesAutoConfiguration.class)
@AutoConfigurationPackage
@Import({KafkaErrorHandlingConfig.class, KafkaTopicsConfig.class, KafkaValidationConfig.class,
        SchedulingConfig.class, OutboxPublisher.class, OutboxRelay.class})
public class MessagingAutoConfiguration {
}
