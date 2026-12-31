package com.bigfito.booking.application;

import com.bigfito.booking.application.port.BookingEventPublisher;
import com.bigfito.booking.application.port.BookingRepository;
import com.bigfito.booking.domain.Booking;
import com.bigfito.booking.domain.BookingFailureReason;
import com.bigfito.booking.domain.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    private BookingEventPublisher bookingEventPublisher;
    @Captor
    private ArgumentCaptor<Booking> savedBooking;

    private final Booking booking = new Booking("show-1", "user-1", List.of("A1"), 500, EXPIRATION);
    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, bookingEventPublisher, new BookingProperties(EXPIRATION));
    }

    @Test
    void storesAPendingBookingAndPublishesItsEvent() {
        when(bookingRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        var command = new BookSeatsCommand("show-1", List.of("A2", "A1", "A2"), "user-1", 500);

        Booking created = service.bookSeats(command);

        verify(bookingRepository).save(savedBooking.capture());
        Booking saved = savedBooking.getValue();
        assertThat(created).isSameAs(saved);
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(saved.getFailureReason()).isNull();
        assertThat(saved.getShowId()).isEqualTo("show-1");
        assertThat(saved.getUserId()).isEqualTo("user-1");
        assertThat(saved.getSeatNumbers()).containsExactly("A2", "A1");
        assertThat(saved.getAmount()).isEqualTo(500);
        assertThat(saved.getExpiresAt()).isEqualTo(saved.getCreatedAt().plus(EXPIRATION));
        verify(bookingEventPublisher).publish(saved);
    }

    @Test
    void findsABooking() {
        givenStoredBooking();

        assertThat(service.findBooking(booking.getBookingId())).isSameAs(booking);
    }

    @Test
    void reportsAnUnknownBooking() {
        UUID unknown = UUID.randomUUID();
        when(bookingRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findBooking(unknown))
                .isInstanceOf(BookingNotFoundException.class)
                .hasMessageContaining(unknown.toString());
    }

    @Test
    void confirmsAPendingBooking() {
        givenStoredBooking();

        service.confirmBooking(booking.getBookingId());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getFailureReason()).isNull();
    }

    @ParameterizedTest
    @EnumSource(BookingFailureReason.class)
    void failsAPendingBookingWithItsReason(BookingFailureReason reason) {
        givenStoredBooking();

        service.failBooking(booking.getBookingId(), reason);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.FAILED);
        assertThat(booking.getFailureReason()).isEqualTo(reason);
    }

    @Test
    void ignoresAnyOutcomeOfAFinishedBooking() {
        givenStoredBooking();
        booking.fail(BookingFailureReason.PAYMENT_DECLINED);

        service.confirmBooking(booking.getBookingId());
        service.failBooking(booking.getBookingId(), BookingFailureReason.BOOKING_EXPIRED);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.FAILED);
        assertThat(booking.getFailureReason()).isEqualTo(BookingFailureReason.PAYMENT_DECLINED);
    }

    @Test
    void ignoresTheOutcomeOfAnUnknownBooking() {
        when(bookingRepository.findById(any())).thenReturn(Optional.empty());

        assertThatCode(() -> service.confirmBooking(booking.getBookingId())).doesNotThrowAnyException();
        assertThatCode(() -> service.failBooking(booking.getBookingId(), BookingFailureReason.SEATS_UNAVAILABLE))
                .doesNotThrowAnyException();
    }

    private void givenStoredBooking() {
        when(bookingRepository.findById(booking.getBookingId())).thenReturn(Optional.of(booking));
    }
}
