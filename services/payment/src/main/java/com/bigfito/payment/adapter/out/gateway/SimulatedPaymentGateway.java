package com.bigfito.payment.adapter.out.gateway;

import com.bigfito.payment.application.port.PaymentGateway;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Simulated payment gateway that approves charges up to {@value #MAX_AMOUNT}.
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    static final long MAX_AMOUNT = 2_000;

    @Override
    public boolean charge(UUID bookingId, long amount) {
        return amount <= MAX_AMOUNT;
    }
}
