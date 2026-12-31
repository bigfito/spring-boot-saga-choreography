package com.bigfito.booking.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Credentials of the only client of the API. The service does not start if any of them is missing or blank.
 */
@Validated
@ConfigurationProperties("app.security")
public record ApiSecurityProperties(@NotBlank String username, @NotBlank String password) {

    /** Keeps the password out of the logs. */
    @Override
    public String toString() {
        return "ApiSecurityProperties[username=" + username + "]";
    }
}
