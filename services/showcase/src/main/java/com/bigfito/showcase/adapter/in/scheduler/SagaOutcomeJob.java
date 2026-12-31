package com.bigfito.showcase.adapter.in.scheduler;

import com.bigfito.showcase.application.SagaService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SagaOutcomeJob {

    private final SagaService sagaService;

    @Scheduled(fixedDelayString = "${app.showcase.outcome-check-interval}")
    public void closeDecidedSagas() {
        sagaService.closeDecidedSagas();
    }
}
