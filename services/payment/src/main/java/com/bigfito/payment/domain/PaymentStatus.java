package com.bigfito.payment.domain;

public enum PaymentStatus {

    /** The booking was charged. */
    COMPLETED,

    /** The charge was rejected: nothing to refund. */
    DECLINED,

    /** The booking was charged and the money was given back. */
    REFUNDED,

    /** The seats were released before any charge: the booking must never be charged. */
    CANCELLED
}
