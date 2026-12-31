package com.bigfito.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * A seat of a show and the booking that holds it, if any.
 * The {@code show} table keeps the theater and the screen of each show: no use case needs them yet.
 */
@Entity
@Table(name = "seat_inventory")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 64)
    private String showId;
    @NotBlank
    @Size(max = 16)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @NotNull
    private SeatStatus status;

    /** Only present while the seat is LOCKED or RESERVED. */
    private UUID currentBookingId;

    @NotNull
    private Instant updatedAt;

    /** Creates a seat that any booking can take. */
    public Seat(String showId, String seatNumber) {
        this.showId = showId;
        this.seatNumber = seatNumber;
        this.status = SeatStatus.AVAILABLE;
    }

    public boolean isAvailable() {
        return status == SeatStatus.AVAILABLE;
    }

    /** Holds the seat while the booking is paid. */
    public void lockFor(UUID bookingId) {
        status = SeatStatus.LOCKED;
        currentBookingId = bookingId;
    }

    /** Sells the seat to the booking that holds it. */
    public void reserve() {
        status = SeatStatus.RESERVED;
    }

    /** Gives the seat back, so another booking can take it. */
    public void release() {
        status = SeatStatus.AVAILABLE;
        currentBookingId = null;
    }

    @PrePersist
    @PreUpdate
    void onSave() {
        updatedAt = Instant.now();
    }
}
