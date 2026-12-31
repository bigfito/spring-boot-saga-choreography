package com.bigfito.payment.application.port;

/**
 * Outbound port that charges a booking amount against the external payment gateway.
 */
public interface PaymentGateway {

    /**
     * Attempts to charge the given amount.
     *
     * @return {@code true} if the charge was approved, {@code false} if declined
     */
    boolean charge(long amount);
}
