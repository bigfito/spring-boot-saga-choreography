package com.bigfito.booking.config;

import com.bigfito.messaging.kafka.KafkaTopicsConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The service does not start with invalid settings")
class PropertiesValidationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(BookingConfig.class, KafkaTopicsConfig.class)
            .withPropertyValues("app.booking.expiration=2m", "app.kafka.partitions=3", "app.kafka.replication-factor=1");

    @Test
    void startsWithValidSettings() {
        runner.run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"app.booking.expiration=0s", "app.booking.expiration=-5m", "app.booking.expiration=",
            "app.kafka.partitions=0", "app.kafka.replication-factor=-1"})
    void failsWithAnInvalidSetting(String property) {
        runner.withPropertyValues(property).run(context -> assertThat(context).hasFailed());
    }
}
