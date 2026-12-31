package com.bigfito.inventory.adapter.in.web;

import com.bigfito.inventory.domain.Seat;
import com.bigfito.inventory.domain.SeatStatus;

import java.util.List;

/**
 * Seats of a show in order. It does not tell which booking holds each one.
 */
public record ShowSeatsResponse(String showId, List<SeatResponse> seats) {

    public record SeatResponse(String seatNumber, SeatStatus status) {
    }

    static ShowSeatsResponse of(String showId, List<Seat> seats) {
        return new ShowSeatsResponse(showId, seats.stream()
                .map(seat -> new SeatResponse(seat.getSeatNumber(), seat.getStatus())).toList());
    }
}
