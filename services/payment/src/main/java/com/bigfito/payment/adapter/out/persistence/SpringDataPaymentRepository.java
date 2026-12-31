package com.bigfito.payment.adapter.out.persistence;

import com.bigfito.payment.application.port.PaymentRepository;
import com.bigfito.payment.domain.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface SpringDataPaymentRepository extends JpaRepository<Payment, String>, PaymentRepository {

    @Override
    boolean existsById(String bookingId);

    @Override
    Payment save(Payment payment);

    /** Loads the payment to change it: other transactions wait until this one ends. */
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findForUpdateByBookingId(String bookingId);
}
