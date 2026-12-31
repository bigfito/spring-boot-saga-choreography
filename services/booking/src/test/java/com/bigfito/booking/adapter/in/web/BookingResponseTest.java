package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.domain.Booking;
import com.bigfito.booking.domain.BookingFailureReason;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookingResponseTest {

    private final Booking booking = new Booking("show-1", "user-1", List.of("A1"), 500, Duration.ofMinutes(2));

    @Test
    void mapsAPendingBookingWithoutReason() {
        assertThat(BookingResponse.from(booking))
                .isEqualTo(new BookingResponse(booking.getBookingId().toString(), "PENDING", null));
    }

    @Test
    void mapsAFailedBookingWithItsReason() {
        booking.fail(BookingFailureReason.SEATS_UNAVAILABLE);

        assertThat(BookingResponse.from(booking))
                .isEqualTo(new BookingResponse(booking.getBookingId().toString(), "FAILED", "SEATS_UNAVAILABLE"));
    }
}
