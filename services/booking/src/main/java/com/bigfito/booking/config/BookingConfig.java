package com.bigfito.booking.config;

import com.bigfito.booking.application.BookingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BookingProperties.class)
public class BookingConfig {
}
