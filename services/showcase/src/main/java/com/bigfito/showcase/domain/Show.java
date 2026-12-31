package com.bigfito.showcase.domain;

import java.util.List;
import java.util.Map;

/**
 * A film in a screen, with its seats in order.
 */
public record Show(String id, String title, int screen, Map<String, SeatStatus> seats) {

    public List<String> seatsWith(SeatStatus status) {
        return seats.entrySet().stream().filter(seat -> seat.getValue() == status).map(Map.Entry::getKey).toList();
    }
}
