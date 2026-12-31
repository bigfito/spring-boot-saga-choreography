package com.bigfito.messaging.kafka;

import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaErrorHandlingConfigTest {

    @Test
    void databaseOutagesAndLockConflictsAreTransientEvenWhenWrapped() {
        assertThat(KafkaErrorHandlingConfig.isTransient(
                new RuntimeException(new DataAccessResourceFailureException("down")))).isTrue();
        assertThat(KafkaErrorHandlingConfig.isTransient(new CannotAcquireLockException("deadlock"))).isTrue();
    }

    @Test
    void programmingAndDataErrorsAreNotTransient() {
        assertThat(KafkaErrorHandlingConfig.isTransient(new IllegalStateException())).isFalse();
        assertThat(KafkaErrorHandlingConfig.isTransient(new DataIntegrityViolationException("duplicate"))).isFalse();
    }
}
