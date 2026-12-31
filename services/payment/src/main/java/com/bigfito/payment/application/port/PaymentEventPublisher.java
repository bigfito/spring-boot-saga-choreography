package com.bigfito.payment.application.port;

import com.bigfito.payment.domain.Payment;

/**
 * Outbound port that announces the outcome of a booking charge.
 */
public interface PaymentEventPublisher {

    void publish(Payment payment);
}
