package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.application.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

@RestController
@RequestMapping("/booking-service")
@RequiredArgsConstructor
@ApiResponse(responseCode = "401", description = "Missing or wrong credentials", content = @Content)
@ApiResponse(responseCode = "500", description = "INTERNAL_ERROR: unexpected failure",
        content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ApiError.class)))
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Requests a booking. It is PENDING until the saga ends: follow the Location header")
    @ApiResponse(responseCode = "202", description = "Booking accepted, not confirmed yet")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED or MALFORMED_REQUEST",
            content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/bookSeat")
    public ResponseEntity<BookingResponse> bookSeat(@Valid @RequestBody BookingRequest request) {
        BookingResponse response = BookingResponse.from(bookingService.bookSeats(request.toCommand()));
        return ResponseEntity.accepted().location(bookingUri(response.reservationId())).body(response);
    }

    @Operation(summary = "Returns the current status of a booking and, if it failed, the reason")
    @ApiResponse(responseCode = "200", description = "Current status of the booking")
    @ApiResponse(responseCode = "400", description = "VALIDATION_FAILED: the reservation id is not a lowercase UUID",
            content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "BOOKING_NOT_FOUND: there is no booking with that id",
            content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/bookings/{reservationId}")
    public BookingResponse findBooking(
            @PathVariable @UUID(letterCase = UUID.LetterCase.LOWER_CASE) String reservationId) {
        return BookingResponse.from(bookingService.findBooking(java.util.UUID.fromString(reservationId)));
    }

    private static URI bookingUri(String reservationId) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/booking-service/bookings/{reservationId}")
                .build(reservationId);
    }
}
