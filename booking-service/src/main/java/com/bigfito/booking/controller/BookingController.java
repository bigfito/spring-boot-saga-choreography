package com.bigfito.booking.controller;

import com.bigfito.booking.dto.BookingRequest;
import com.bigfito.booking.dto.BookingResponse;
import com.bigfito.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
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

@RestController
@RequestMapping("/booking-service")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Requests a booking. It is PENDING until the saga ends: follow the Location header")
    @ApiResponse(responseCode = "202", description = "Booking accepted, not confirmed yet")
    @PostMapping("/bookSeat")
    public ResponseEntity<BookingResponse> bookSeat(@Valid @RequestBody BookingRequest request) {
        BookingResponse response = bookingService.bookSeats(request);
        return ResponseEntity.accepted().location(bookingUri(response.reservationId())).body(response);
    }

    @Operation(summary = "Returns the current status of a booking and, if it failed, the reason")
    @GetMapping("/bookings/{reservationId}")
    public BookingResponse findBooking(
            @PathVariable @UUID(letterCase = UUID.LetterCase.LOWER_CASE) String reservationId) {
        return bookingService.findBooking(reservationId);
    }

    private static URI bookingUri(String reservationId) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/booking-service/bookings/{reservationId}")
                .build(reservationId);
    }
}
