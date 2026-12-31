package com.bigfito.inventory.adapter.in.scheduler;

import com.bigfito.inventory.application.DemoSeatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DemoSeatsJobTest {

    @Mock
    private DemoSeatService demoSeatService;

    @Test
    @DisplayName("Only the configured shows are replenished, after the configured time")
    void usesTheConfiguration() {
        var properties = new DemoSeatsProperties(List.of("SHOW_101"), Duration.ofMinutes(2), Duration.ofSeconds(10));

        new DemoSeatsJob(demoSeatService, properties).replenish();

        var soldBefore = ArgumentCaptor.forClass(Instant.class);
        verify(demoSeatService).replenish(eq(List.of("SHOW_101")), soldBefore.capture());
        assertThat(soldBefore.getValue())
                .isCloseTo(Instant.now().minus(Duration.ofMinutes(2)), within(10, ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("An empty list of shows turns the replenishment off")
    void canBeTurnedOff() {
        var source = new MapConfigurationPropertySource(Map.of("app.demo-seats.show-ids", "",
                "app.demo-seats.sold-for", "2m", "app.demo-seats.check-interval", "10s"));

        assertThat(new Binder(source).bind("app.demo-seats", DemoSeatsProperties.class).get().showIds()).isEmpty();
    }
}
