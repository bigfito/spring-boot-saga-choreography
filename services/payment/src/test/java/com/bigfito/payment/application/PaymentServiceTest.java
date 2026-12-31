package com.bigfito.payment.application;

import com.bigfito.payment.application.port.PaymentEventPublisher;
import com.bigfito.payment.application.port.PaymentGateway;
import com.bigfito.payment.application.port.PaymentRepository;
import com.bigfito.payment.domain.Payment;
import com.bigfito.payment.domain.PaymentStatus;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final UUID BOOKING_ID = UUID.randomUUID();
    private static final long AMOUNT = 500;

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private PaymentEventPublisher paymentEventPublisher;
    @InjectMocks
    private PaymentService paymentService;

    @ParameterizedTest(name = "approved={0} -> {1}")
    @CsvSource({"true, COMPLETED", "false, DECLINED"})
    @DisplayName("Stores the gateway outcome and publishes the payment event")
    void chargesAccordingToGatewayOutcome(boolean approved, PaymentStatus expectedStatus) {
        when(paymentRepository.existsById(BOOKING_ID)).thenReturn(false);
        when(paymentGateway.charge(BOOKING_ID, AMOUNT)).thenReturn(approved);

        paymentService.charge(BOOKING_ID, AMOUNT);

        Payment saved = savedPayment();
        assertThat(saved)
                .returns(BOOKING_ID, Payment::getBookingId)
                .returns(AMOUNT, Payment::getAmount)
                .returns(expectedStatus, Payment::getStatus);
        verify(paymentEventPublisher).publish(saved);
    }

    @Test
    @DisplayName("Does not call the gateway or publish again when the booking already has a payment")
    void doesNotChargeTwice() {
        when(paymentRepository.existsById(BOOKING_ID)).thenReturn(true);

        paymentService.charge(BOOKING_ID, AMOUNT);

        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(paymentGateway, paymentEventPublisher);
    }

    @Test
    @DisplayName("Refunds a charged booking when its seats are released")
    void refundsChargedBooking() {
        Payment payment = storedPayment(PaymentStatus.COMPLETED);

        paymentService.cancel(BOOKING_ID, AMOUNT);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verifyNoInteractions(paymentGateway, paymentEventPublisher);
    }

    @ParameterizedTest
    @EnumSource(names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Changes nothing when there is no money to give back")
    void ignoresReleaseWithoutCharge(PaymentStatus status) {
        Payment payment = storedPayment(status);

        paymentService.cancel(BOOKING_ID, AMOUNT);

        assertThat(payment.getStatus()).isEqualTo(status);
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(paymentGateway, paymentEventPublisher);
    }

    @Test
    @DisplayName("Stores a cancelled payment when the seats are released before the charge")
    void cancelsBookingWithoutPayment() {
        when(paymentRepository.findForUpdateByBookingId(BOOKING_ID)).thenReturn(Optional.empty());

        paymentService.cancel(BOOKING_ID, AMOUNT);

        assertThat(savedPayment().getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        verifyNoInteractions(paymentGateway, paymentEventPublisher);
    }

    private Payment storedPayment(PaymentStatus status) {
        Payment payment = new Payment(BOOKING_ID, AMOUNT, status);
        when(paymentRepository.findForUpdateByBookingId(BOOKING_ID)).thenReturn(Optional.of(payment));
        return payment;
    }

    private Payment savedPayment() {
        var captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        return captor.getValue();
    }
}
