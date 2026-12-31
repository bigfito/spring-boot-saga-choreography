package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.application.BookSeatsCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookingRequest(@NotBlank @Size(max = 64) String showId,
                             @NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 16) String> seatIds,
                             @NotBlank @Size(max = 64) String userId,
                             @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @Positive long amount) {

    public BookSeatsCommand toCommand() {
        return new BookSeatsCommand(showId, seatIds, userId, amount);
    }
}
