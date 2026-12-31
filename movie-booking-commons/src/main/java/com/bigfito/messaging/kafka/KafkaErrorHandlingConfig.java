package com.bigfito.messaging.kafka;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.util.backoff.FixedBackOff;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Error policy shared by every {@code @KafkaListener}. Spring Boot applies the handler to the listener containers.
 * <ul>
 *   <li>Database unavailable or lock conflict: retry until it recovers, without losing the message or its order.</li>
 *   <li>Unreadable message: straight to the dead letter topic, so it does not block its partition.</li>
 *   <li>Any other error: a few retries and then the dead letter topic.</li>
 * </ul>
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final long RETRY_INTERVAL_MS = 1_000L;
    private static final long MAX_RETRIES = 3L;
    private static final long MAX_TRANSIENT_INTERVAL_MS = 10_000L;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(DeadLetterPublishingRecoverer recoverer) {
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRIES));
        // Returning null keeps the default back off.
        handler.setBackOffFunction((record, exception) -> isTransient(exception) ? retryUntilRecovered() : null);
        return handler;
    }

    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(ProducerFactory<Object, Object> producerFactory,
                                                                       KafkaTemplate<Object, Object> jsonTemplate) {
        // Unreadable messages arrive as raw bytes and must be stored exactly as they were received.
        var bytesTemplate = new KafkaTemplate<>(producerFactory,
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class));
        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, bytesTemplate);
        templates.put(Object.class, jsonTemplate);
        return new DeadLetterPublishingRecoverer(templates);
    }

    static boolean isTransient(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof TransientDataAccessException
                    || cause instanceof DataAccessResourceFailureException
                    || cause instanceof CannotCreateTransactionException) {
                return true;
            }
        }
        return false;
    }

    private static BackOff retryUntilRecovered() {
        var backOff = new ExponentialBackOff(RETRY_INTERVAL_MS, 2);
        backOff.setMaxInterval(MAX_TRANSIENT_INTERVAL_MS);
        return backOff;
    }
}
