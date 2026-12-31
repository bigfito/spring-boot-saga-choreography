package com.bigfito.payment.service;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.messaging.outbox.OutboxPublisher;
import com.bigfito.payment.entity.Payment;
import com.bigfito.payment.entity.PaymentStatus;
import com.bigfito.payment.repository.PaymentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.bigfito.messaging.kafka.KafkaConstants.PAYMENT_EVENTS_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String BOOKING_ID = "b1";

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OutboxPublisher outboxPublisher;
    @InjectMocks
    private PaymentService paymentService;

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"1, COMPLETED", "1999, COMPLETED", "2000, COMPLETED", "2001, DECLINED"})
    @DisplayName("Charges up to the limit, declines above it and publishes the result")
    void chargesUpToTheLimit(long amount, PaymentStatus expectedStatus) {
        when(paymentRepository.existsById(BOOKING_ID)).thenReturn(false);

        paymentService.charge(locked(amount));

        assertThat(savedPayment())
                .returns(BOOKING_ID, Payment::getBookingId)
                .returns(amount, Payment::getAmount)
                .returns(expectedStatus, Payment::getStatus);
        verify(outboxPublisher).publish(PAYMENT_EVENTS_TOPIC, BOOKING_ID,
                new BookingPaymentEvent(BOOKING_ID, expectedStatus == PaymentStatus.COMPLETED, amount));
    }

    @Test
    @DisplayName("Does not charge a booking that already has a payment")
    void doesNotChargeTwice() {
        when(paymentRepository.existsById(BOOKING_ID)).thenReturn(true);

        paymentService.charge(locked(500));

        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(outboxPublisher);
    }

    @Test
    @DisplayName("Refunds a charged booking when its seats are released")
    void refundsChargedBooking() {
        Payment payment = storedPayment(PaymentStatus.COMPLETED);

        paymentService.cancel(released());

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verifyNoInteractions(outboxPublisher);
    }

    @ParameterizedTest
    @EnumSource(names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Changes nothing when there is no money to give back")
    void ignoresReleaseWithoutCharge(PaymentStatus status) {
        Payment payment = storedPayment(status);

        paymentService.cancel(released());

        assertThat(payment.getStatus()).isEqualTo(status);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Stores a cancelled payment when the seats are released before the charge")
    void cancelsBookingWithoutPayment() {
        when(paymentRepository.findForUpdateByBookingId(BOOKING_ID)).thenReturn(Optional.empty());

        paymentService.cancel(released());

        assertThat(savedPayment().getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        verifyNoInteractions(outboxPublisher);
    }

    private Payment storedPayment(PaymentStatus status) {
        Payment payment = new Payment(BOOKING_ID, 500, status);
        when(paymentRepository.findForUpdateByBookingId(BOOKING_ID)).thenReturn(Optional.of(payment));
        return payment;
    }

    private Payment savedPayment() {
        var captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        return captor.getValue();
    }

    private static SeatReservationEvent locked(long amount) {
        return new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.LOCKED, amount, null);
    }

    private static SeatReservationEvent released() {
        return new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.RELEASED, 500, FailureReason.BOOKING_EXPIRED);
    }
}
