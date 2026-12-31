package com.bigfito.booking.adapter.in.web;

/**
 * Value of the {@code errorCode} property of the error responses, so clients do not have to parse messages.
 */
public enum ErrorCode {

    /** No booking has the given reservation id. */
    BOOKING_NOT_FOUND,

    /** Some fields are not valid: the {@code errors} property lists them. */
    VALIDATION_FAILED,

    /** The body is missing, is not JSON or has a value of the wrong type. */
    MALFORMED_REQUEST,

    /** Unexpected failure: the service log has the details. */
    INTERNAL_ERROR
}
