package com.bigfito.payment.repository;

import com.bigfito.payment.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    /** Loads the payment to change it: other transactions wait until this one ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findForUpdateByBookingId(String bookingId);
}
