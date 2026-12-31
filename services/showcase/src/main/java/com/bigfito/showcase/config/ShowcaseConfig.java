package com.bigfito.showcase.config;

import com.bigfito.messaging.kafka.KafkaTopicsConfig;
import com.bigfito.showcase.application.SeatPrice;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Declares the topics too, so this service can start before the ones that publish in them.
 */
@Configuration
@EnableScheduling
@Import(KafkaTopicsConfig.class)
public class ShowcaseConfig {

    @Bean
    SeatPrice seatPrice(ShowcaseProperties properties) {
        return new SeatPrice(properties.seatPrice());
    }
}
