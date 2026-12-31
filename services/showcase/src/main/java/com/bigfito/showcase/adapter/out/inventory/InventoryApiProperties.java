package com.bigfito.showcase.adapter.out.inventory;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * Address of seat-inventory-service.
 */
@Validated
@ConfigurationProperties("app.inventory-api")
public record InventoryApiProperties(@NotNull URI url) {
}
