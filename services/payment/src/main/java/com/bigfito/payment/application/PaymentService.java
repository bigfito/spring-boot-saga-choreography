package com.bigfito.payment.application;

import com.bigfito.payment.application.port.PaymentEventPublisher;
import com.bigfito.payment.application.port.PaymentGateway;
import com.bigfito.payment.application.port.PaymentRepository;
import com.bigfito.payment.domain.Payment;
import com.bigfito.payment.domain.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Coordinates booking charges and refunds. Every operation can be repeated for the same booking without charging or
 * refunding twice.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentEventPublisher paymentEventPublisher;

    /**
     * Charges the booking and announces the result, unless the booking already has a payment.
     */
    @Transactional
    public void charge(UUID bookingId, long amount) {
        if (paymentRepository.existsById(bookingId)) {
            log.info("Booking {} already has a payment, it is not charged again", bookingId);
            return;
        }
        boolean approved = paymentGateway.charge(bookingId, amount);
        PaymentStatus status = approved ? PaymentStatus.COMPLETED : PaymentStatus.DECLINED;
        Payment payment = new Payment(bookingId, amount, status);
        paymentRepository.save(payment);
        paymentEventPublisher.publish(payment);
        log.info("Payment of booking {} for {}: {}", bookingId, amount, status);
    }

    /**
     * Refunds the booking if it was charged. If it has no payment yet, blocks any later charge.
     */
    @Transactional
    public void cancel(UUID bookingId, long amount) {
        paymentRepository.findForUpdateByBookingId(bookingId)
                .ifPresentOrElse(this::refundIfCharged, () -> blockLaterCharge(bookingId, amount));
    }

    private void refundIfCharged(Payment payment) {
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            log.info("Nothing to refund for booking {}, its payment is {}", payment.getBookingId(), payment.getStatus());
            return;
        }
        payment.markRefunded();
        log.info("Refunded {} to booking {}", payment.getAmount(), payment.getBookingId());
    }

    private void blockLaterCharge(UUID bookingId, long amount) {
        paymentRepository.save(new Payment(bookingId, amount, PaymentStatus.CANCELLED));
        log.info("Booking {} was released before being charged, its payment is cancelled", bookingId);
    }
}
