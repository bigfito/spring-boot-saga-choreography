package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.SeatStatus;
import com.bigfito.showcase.domain.Show;

import java.util.List;

/**
 * Endings that a visitor can choose. Each one selects the seats that cause it with the real rules, except the outage.
 */
public enum DemoEnding {
    SUCCESS,
    DECLINED,
    TAKEN,
    OUTAGE;

    List<String> seatsOf(Show show) {
        List<String> free = show.seatsWith(SeatStatus.FREE);
        return switch (this) {
            case SUCCESS -> free.subList(0, 2);
            case DECLINED -> free;
            case TAKEN -> show.seatsWith(SeatStatus.SOLD);
            case OUTAGE -> free.subList(0, 1);
        };
    }

    DemoEnding next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
