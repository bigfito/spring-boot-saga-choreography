package com.bigfito.showcase.application.port;

import com.bigfito.showcase.domain.SeatMap;

/**
 * API of seat-inventory-service.
 */
public interface SeatInventory {

    /**
     * @throws com.bigfito.showcase.application.ServiceUnavailableException if the inventory does not answer
     */
    SeatMap seatsOf(String showId);
}
