package com.bigfito.payment.service;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.messaging.outbox.OutboxPublisher;
import com.bigfito.payment.entity.Payment;
import com.bigfito.payment.entity.PaymentStatus;
import com.bigfito.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.bigfito.messaging.kafka.KafkaConstants.PAYMENT_EVENTS_TOPIC;

/**
 * Simulated payment gateway. Every operation can be repeated for the same booking without charging or refunding twice.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final long MAX_AMOUNT = 2_000;

    private final PaymentRepository paymentRepository;
    private final OutboxPublisher outboxPublisher;

    /**
     * Charges the booking and announces the result, unless the booking already has a payment.
     */
    @Transactional
    public void charge(SeatReservationEvent event) {
        String bookingId = event.bookingId();
        if (paymentRepository.existsById(bookingId)) {
            log.info("Booking {} already has a payment, it is not charged again", bookingId);
            return;
        }
        PaymentStatus status = simulateCharge(event.amount());
        paymentRepository.save(new Payment(bookingId, event.amount(), status));
        outboxPublisher.publish(PAYMENT_EVENTS_TOPIC, bookingId,
                new BookingPaymentEvent(bookingId, status == PaymentStatus.COMPLETED, event.amount()));
        log.info("Payment of booking {} for {}: {}", bookingId, event.amount(), status);
    }

    /**
     * Refunds the booking if it was charged. If it has no payment yet, blocks any later charge.
     */
    @Transactional
    public void cancel(SeatReservationEvent event) {
        paymentRepository.findForUpdateByBookingId(event.bookingId())
                .ifPresentOrElse(this::refundIfCharged, () -> blockLaterCharge(event));
    }

    private PaymentStatus simulateCharge(long amount) {
        return amount > MAX_AMOUNT ? PaymentStatus.DECLINED : PaymentStatus.COMPLETED;
    }

    private void refundIfCharged(Payment payment) {
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            log.info("Nothing to refund for booking {}, its payment is {}", payment.getBookingId(), payment.getStatus());
            return;
        }
        payment.markRefunded();
        log.info("Refunded {} to booking {}", payment.getAmount(), payment.getBookingId());
    }

    private void blockLaterCharge(SeatReservationEvent event) {
        paymentRepository.save(new Payment(event.bookingId(), event.amount(), PaymentStatus.CANCELLED));
        log.info("Booking {} was released before being charged, its payment is cancelled", event.bookingId());
    }
}
