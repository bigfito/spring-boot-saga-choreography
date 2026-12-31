package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.SeatStatus;

import java.util.List;

/**
 * Endings that a visitor can choose. Each one selects the seats that cause it with the real rules, except the outage.
 */
public enum DemoEnding {
    SUCCESS(SeatStatus.FREE, 1, 2),
    /** Three seats cost more than the payment limit. */
    DECLINED(SeatStatus.FREE, 3, 3),
    TAKEN(SeatStatus.SOLD, 1, 1),
    OUTAGE(SeatStatus.FREE, 1, 1);

    private final SeatStatus status;
    private final int fewestSeats;
    private final int mostSeats;

    DemoEnding(SeatStatus status, int fewestSeats, int mostSeats) {
        this.status = status;
        this.fewestSeats = fewestSeats;
        this.mostSeats = mostSeats;
    }

    int mostSeats() {
        return mostSeats;
    }

    /** Whether the show has the seats that this ending needs right now. */
    boolean isPossible(SeatMap seats) {
        return seats.with(status).size() >= fewestSeats;
    }

    /** @return empty if the ending is not possible */
    List<String> seatsOf(SeatMap seats) {
        return isPossible(seats) ? seats.with(status).stream().limit(mostSeats).toList() : List.of();
    }

    DemoEnding next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
