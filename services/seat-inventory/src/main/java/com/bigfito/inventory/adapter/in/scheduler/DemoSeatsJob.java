package com.bigfito.inventory.adapter.in.scheduler;

import com.bigfito.inventory.application.DemoSeatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@EnableConfigurationProperties(DemoSeatsProperties.class)
@RequiredArgsConstructor
@Slf4j
public class DemoSeatsJob {

    private final DemoSeatService demoSeatService;
    private final DemoSeatsProperties properties;

    @Scheduled(fixedDelayString = "${app.demo-seats.check-interval}")
    public void replenish() {
        int seats = demoSeatService.replenish(properties.showIds(), Instant.now().minus(properties.soldFor()));
        if (seats > 0) {
            log.info("{} demo seats are on sale again", seats);
        }
    }
}
