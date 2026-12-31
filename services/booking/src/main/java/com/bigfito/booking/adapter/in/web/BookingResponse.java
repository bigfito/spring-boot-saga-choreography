package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.domain.Booking;

/**
 * @param reservationId public code of the booking, used to query its status
 * @param status        PENDING, CONFIRMED or FAILED
 * @param failureReason only present when the status is FAILED
 */
public record BookingResponse(String reservationId, String status, String failureReason) {

    public static BookingResponse from(Booking booking) {
        var reason = booking.getFailureReason();
        return new BookingResponse(booking.getBookingId().toString(), booking.getStatus().name(),
                reason == null ? null : reason.name());
    }
}
