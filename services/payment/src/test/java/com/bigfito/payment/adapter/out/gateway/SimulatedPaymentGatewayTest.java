package com.bigfito.payment.adapter.out.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatedPaymentGatewayTest {

    private final SimulatedPaymentGateway gateway = new SimulatedPaymentGateway();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"1, true", "1999, true", "2000, true", "2001, false"})
    @DisplayName("Approves charges up to 2000 and declines above it")
    void chargesUpToTheLimit(long amount, boolean expectedOutcome) {
        assertThat(gateway.charge(UUID.randomUUID(), amount)).isEqualTo(expectedOutcome);
    }
}
