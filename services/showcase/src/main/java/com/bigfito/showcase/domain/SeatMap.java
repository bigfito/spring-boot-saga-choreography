package com.bigfito.showcase.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Seats of a show, in order, as they were when they were read.
 */
public record SeatMap(Map<String, SeatStatus> seats) {

    public SeatMap {
        seats = Collections.unmodifiableMap(new LinkedHashMap<>(seats));
    }

    public List<String> with(SeatStatus status) {
        return seats.entrySet().stream().filter(seat -> seat.getValue() == status).map(Map.Entry::getKey).toList();
    }

    public boolean containsAll(Collection<String> seatIds) {
        return seats.keySet().containsAll(seatIds);
    }
}
