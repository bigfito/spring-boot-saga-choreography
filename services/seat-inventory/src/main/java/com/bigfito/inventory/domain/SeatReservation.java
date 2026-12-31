package com.bigfito.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

/**
 * Outcome of a booking in this service. There is one row per booking, also for the rejected ones.
 * <p>
 * The id is assigned by booking-service. {@link Persistable} makes Spring Data insert new reservations instead of
 * merging them, so a duplicate fails on the primary key and never overwrites the stored outcome.
 */
@Entity
@Table(name = "seat_reservation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SeatReservation implements Persistable<UUID> {

    @Id
    @NotNull
    private UUID bookingId;
    @NotBlank
    @Size(max = 64)
    private String showId;
    /** Whole credits, without decimals. */
    @Positive
    private long amount;

    @Enumerated(EnumType.STRING)
    @NotNull
    private ReservationStatus status;

    @Enumerated(EnumType.STRING)
    private ReservationFailureReason failureReason;

    @NotNull
    private Instant expiresAt;
    @NotNull
    private Instant createdAt;
    @NotNull
    private Instant updatedAt;

    @Transient
    private boolean isNew = true;

    private SeatReservation(UUID bookingId, String showId, long amount, Instant expiresAt,
                            ReservationStatus status, ReservationFailureReason failureReason) {
        this.bookingId = bookingId;
        this.showId = showId;
        this.amount = amount;
        this.expiresAt = expiresAt;
        this.status = status;
        this.failureReason = failureReason;
    }

    /** Reservation of a booking whose seats are held until it is paid or expires. */
    public static SeatReservation locked(UUID bookingId, String showId, long amount, Instant expiresAt) {
        return new SeatReservation(bookingId, showId, amount, expiresAt, ReservationStatus.LOCKED, null);
    }

    /** Reservation of a booking that could not get its seats. */
    public static SeatReservation rejected(UUID bookingId, String showId, long amount, Instant expiresAt,
                                           ReservationFailureReason reason) {
        return new SeatReservation(bookingId, showId, amount, expiresAt, ReservationStatus.REJECTED, reason);
    }

    @Override
    public UUID getId() {
        return bookingId;
    }

    public boolean isLocked() {
        return status == ReservationStatus.LOCKED;
    }

    public void confirm() {
        status = ReservationStatus.CONFIRMED;
    }

    public void release(ReservationFailureReason reason) {
        status = ReservationStatus.RELEASED;
        failureReason = reason;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        isNew = false;
    }
}
