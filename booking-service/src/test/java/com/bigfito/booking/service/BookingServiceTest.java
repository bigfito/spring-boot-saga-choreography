package com.bigfito.booking.service;

import com.bigfito.booking.config.BookingProperties;
import com.bigfito.booking.dto.BookingRequest;
import com.bigfito.booking.dto.BookingResponse;
import com.bigfito.booking.entity.Booking;
import com.bigfito.booking.entity.BookingStatus;
import com.bigfito.booking.exception.BookingNotFoundException;
import com.bigfito.booking.repository.BookingRepository;
import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.messaging.outbox.OutboxPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Duration EXPIRATION = Duration.ofMinutes(2);

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Captor
    private ArgumentCaptor<Booking> savedBooking;

    private final Booking booking = new Booking("show-1", "user-1", List.of("A1"), 500, EXPIRATION);
    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, outboxPublisher, new BookingProperties(EXPIRATION));
    }

    @Test
    void storesAPendingBookingAndPublishesItsEvent() {
        when(bookingRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        var request = new BookingRequest("show-1", List.of("A2", "A1", "A2"), "user-1", 500);

        BookingResponse response = service.bookSeats(request);

        verify(bookingRepository).save(savedBooking.capture());
        Booking saved = savedBooking.getValue();
        assertThat(response).isEqualTo(new BookingResponse(saved.getBookingCode(), "PENDING", null));
        verify(outboxPublisher).publish("movie-booking-events", saved.getBookingCode(),
                new BookingCreatedEvent(saved.getBookingCode(), "user-1", "show-1", List.of("A2", "A1"), 500,
                        saved.getCreatedAt().plus(EXPIRATION)));
    }

    @Test
    void findsABooking() {
        givenStoredBooking();

        assertThat(service.findBooking(booking.getBookingCode()))
                .isEqualTo(new BookingResponse(booking.getBookingCode(), "PENDING", null));
    }

    @Test
    void reportsAnUnknownBooking() {
        when(bookingRepository.findByBookingCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findBooking("unknown"))
                .isInstanceOf(BookingNotFoundException.class)
                .hasMessageContaining("unknown");
    }

    @ParameterizedTest
    @CsvSource({
            "LOCKED,    ,                  PENDING",
            "CONFIRMED, ,                  CONFIRMED",
            "REJECTED,  SEATS_UNAVAILABLE, FAILED",
            "RELEASED,  PAYMENT_DECLINED,  FAILED"
    })
    void appliesEachEventToAPendingBooking(SeatReservationStatus status, FailureReason reason, BookingStatus expected) {
        givenStoredBooking();

        service.applySeatReservation(event(status, reason));

        assertThat(booking.getStatus()).isEqualTo(expected);
        assertThat(booking.getFailureReason()).isEqualTo(reason);
    }

    @ParameterizedTest
    @EnumSource(SeatReservationStatus.class)
    void ignoresAnyEventOfAFinishedBooking(SeatReservationStatus status) {
        givenStoredBooking();
        booking.fail(FailureReason.PAYMENT_DECLINED);

        service.applySeatReservation(event(status, FailureReason.BOOKING_EXPIRED));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.FAILED);
        assertThat(booking.getFailureReason()).isEqualTo(FailureReason.PAYMENT_DECLINED);
    }

    @Test
    void ignoresTheEventOfAnUnknownBooking() {
        when(bookingRepository.findByBookingCode(any())).thenReturn(Optional.empty());

        assertThatCode(() -> service.applySeatReservation(event(SeatReservationStatus.CONFIRMED, null)))
                .doesNotThrowAnyException();
    }

    private void givenStoredBooking() {
        when(bookingRepository.findByBookingCode(booking.getBookingCode())).thenReturn(Optional.of(booking));
    }

    private SeatReservationEvent event(SeatReservationStatus status, FailureReason reason) {
        return new SeatReservationEvent(booking.getBookingCode(), status, 500, reason);
    }
}
