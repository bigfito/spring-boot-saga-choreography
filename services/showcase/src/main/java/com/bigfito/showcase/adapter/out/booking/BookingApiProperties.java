package com.bigfito.showcase.adapter.out.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * Address and credentials of booking-service. They never reach the browser.
 */
@Validated
@ConfigurationProperties("app.booking-api")
public record BookingApiProperties(@NotNull URI url, @NotBlank String username, @NotBlank String password) {

    /** Keeps the password out of the logs. */
    @Override
    public String toString() {
        return "BookingApiProperties[url=%s, username=%s]".formatted(url, username);
    }
}
