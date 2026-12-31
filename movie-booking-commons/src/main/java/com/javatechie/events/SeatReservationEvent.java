package com.javatechie.events;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Published by seat-inventory-service every time a reservation changes its status.
 *
 * @param reason only present when the status is REJECTED or RELEASED
 */
public record SeatReservationEvent(@NotBlank @Size(max = 64) String bookingId,
                                   @NotNull SeatReservationStatus status,
                                   @Positive long amount,
                                   FailureReason reason) {

    @JsonIgnore
    @AssertTrue(message = "reason must be present only when the status is REJECTED or RELEASED")
    public boolean isReasonConsistent() {
        boolean failed = status == SeatReservationStatus.REJECTED || status == SeatReservationStatus.RELEASED;
        return failed == (reason != null);
    }
}
