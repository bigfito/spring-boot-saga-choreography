package com.bigfito.booking.mapper;

import com.bigfito.booking.dto.BookingResponse;
import com.bigfito.booking.entity.Booking;
import com.bigfito.events.FailureReason;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntityToBookingResponseMapperTest {

    private final Booking booking = new Booking("show-1", "user-1", List.of("A1"), 500, Duration.ofMinutes(2));

    @Test
    void mapsAPendingBookingWithoutReason() {
        assertThat(EntityToBookingResponseMapper.map(booking))
                .isEqualTo(new BookingResponse(booking.getBookingCode(), "PENDING", null));
    }

    @Test
    void mapsAFailedBookingWithItsReason() {
        booking.fail(FailureReason.SEATS_UNAVAILABLE);

        assertThat(EntityToBookingResponseMapper.map(booking))
                .isEqualTo(new BookingResponse(booking.getBookingCode(), "FAILED", "SEATS_UNAVAILABLE"));
    }
}
