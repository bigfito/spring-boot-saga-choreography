package com.bigfito.payment.application.port;

import java.util.UUID;

/**
 * Outbound port that charges a booking amount against the external payment gateway.
 */
public interface PaymentGateway {

    /**
     * Attempts to charge the given amount.
     *
     * @param bookingId identifies the charge, so a real gateway can reject a repeated one
     * @return {@code true} if the charge was approved, {@code false} if declined
     */
    boolean charge(UUID bookingId, long amount);
}
