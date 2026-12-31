package com.bigfito.payment.application.port;

import com.bigfito.payment.domain.Payment;

import java.util.Optional;

/**
 * Outbound port for persisting and locking booking payments.
 */
public interface PaymentRepository {

    boolean existsById(String bookingId);

    Payment save(Payment payment);

    /**
     * Loads the payment to change it: other transactions wait until this one ends.
     */
    Optional<Payment> findForUpdateByBookingId(String bookingId);
}
