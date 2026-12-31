package com.javatechie.response;

/**
 * @param reservationId public code of the booking, used to query its status
 * @param status        PENDING, CONFIRMED or FAILED
 * @param failureReason only present when the status is FAILED
 */
public record BookingResponse(String reservationId, String status, String failureReason) {
}
