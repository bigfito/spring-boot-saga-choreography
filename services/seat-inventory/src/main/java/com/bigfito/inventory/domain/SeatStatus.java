package com.bigfito.inventory.domain;

/**
 * Situation of a seat. The values are stored in the database, which only accepts these three.
 */
public enum SeatStatus {
    /** Free: any booking can take it. */
    AVAILABLE,
    /** Held by a booking until it is paid, declined or expires. */
    LOCKED,
    /** Sold. */
    RESERVED
}
