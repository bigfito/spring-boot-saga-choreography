package com.bigfito.inventory.adapter.in.scheduler;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * @param showIds       only the seats of these shows are replenished. None if it is empty
 * @param soldFor       how long a seat stays sold
 * @param checkInterval how often the sold seats are checked
 */
@Validated
@ConfigurationProperties("app.demo-seats")
public record DemoSeatsProperties(@NotNull List<String> showIds,
                                  @NotNull Duration soldFor,
                                  @NotNull Duration checkInterval) {
}
