package com.bigfito.booking.adapter.in.kafka;

import com.bigfito.booking.application.BookingService;
import com.bigfito.booking.domain.BookingFailureReason;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SeatReservationEventListenerTest {

    private static final UUID BOOKING_ID = UUID.randomUUID();

    @Mock
    private BookingService bookingService;
    @InjectMocks
    private SeatReservationEventListener listener;

    @Test
    @DisplayName("LOCKED does not modify the booking")
    void ignoresLockedStatus() {
        listener.consume(new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.LOCKED, 500, null));

        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("CONFIRMED confirms the booking")
    void confirmsBooking() {
        listener.consume(new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.CONFIRMED, 500, null));

        verify(bookingService).confirmBooking(BOOKING_ID);
    }

    @ParameterizedTest
    @EnumSource(FailureReason.class)
    @DisplayName("REJECTED fails the booking translating every contract failure reason")
    void failsRejectedBookingWithTranslatedReason(FailureReason contractReason) {
        listener.consume(new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.REJECTED, 500, contractReason));

        verify(bookingService).failBooking(BOOKING_ID, BookingFailureReason.valueOf(contractReason.name()));
    }

    @ParameterizedTest
    @EnumSource(FailureReason.class)
    @DisplayName("RELEASED fails the booking translating every contract failure reason")
    void failsReleasedBookingWithTranslatedReason(FailureReason contractReason) {
        listener.consume(new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.RELEASED, 500, contractReason));

        verify(bookingService).failBooking(BOOKING_ID, BookingFailureReason.valueOf(contractReason.name()));
    }

    @Test
    @DisplayName("Lets errors reach the shared Kafka error handler")
    void propagatesErrors() {
        var event = new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.CONFIRMED, 500, null);
        var failure = new IllegalStateException("database error");
        doThrow(failure).when(bookingService).confirmBooking(BOOKING_ID);

        assertThatThrownBy(() -> listener.consume(event)).isSameAs(failure);
    }
}
