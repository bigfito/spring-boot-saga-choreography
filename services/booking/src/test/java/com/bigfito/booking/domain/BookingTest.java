package com.bigfito.booking.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingTest {

    private final Booking booking = newBooking(List.of("A1"));

    @Test
    void startsPendingWithAnIdAndADeadline() {
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(booking.getFailureReason()).isNull();
        assertThat(booking.getBookingId()).isNotNull().isNotEqualTo(newBooking(List.of("A1")).getBookingId());
        assertThat(booking.getUpdatedAt()).isEqualTo(booking.getCreatedAt());
        assertThat(booking.getExpiresAt()).isEqualTo(booking.getCreatedAt().plus(Duration.ofMinutes(2)));
    }

    @Test
    void dropsRepeatedSeatsKeepingTheOrder() {
        assertThat(newBooking(List.of("B2", "A1", "B2", "C3", "A1")).getSeatNumbers()).containsExactly("B2", "A1", "C3");
    }

    @Test
    void confirmsAPendingBooking() {
        booking.confirm();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getFailureReason()).isNull();
    }

    @Test
    void failsAPendingBookingWithItsReason() {
        booking.fail(BookingFailureReason.PAYMENT_DECLINED);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.FAILED);
        assertThat(booking.getFailureReason()).isEqualTo(BookingFailureReason.PAYMENT_DECLINED);
    }

    @Test
    void doesNotFailWithoutAReason() {
        assertThatNullPointerException().isThrownBy(() -> booking.fail(null));
        assertThat(booking.isPending()).isTrue();
    }

    @Test
    void aFinishedBookingCannotChange() {
        booking.confirm();

        assertThatThrownBy(() -> booking.fail(BookingFailureReason.BOOKING_EXPIRED)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(booking::confirm).isInstanceOf(IllegalStateException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void remembersWhenItFinished() {
        Instant before = Instant.now();

        booking.confirm();

        assertThat(booking.getUpdatedAt()).isBetween(before, Instant.now());
    }

    private static Booking newBooking(List<String> seatIds) {
        return new Booking("show-1", "user-1", seatIds, 500, Duration.ofMinutes(2));
    }
}
