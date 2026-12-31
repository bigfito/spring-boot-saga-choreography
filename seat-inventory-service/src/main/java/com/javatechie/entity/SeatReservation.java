package com.javatechie.entity;

import com.javatechie.events.BookingCreatedEvent;
import com.javatechie.events.FailureReason;
import com.javatechie.events.SeatReservationEvent;
import com.javatechie.events.SeatReservationStatus;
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
public class SeatReservation implements Persistable<String> {

    @Id
    @NotBlank
    @Size(max = 64)
    private String bookingId;
    @NotBlank
    @Size(max = 64)
    private String showId;
    @Positive
    private long amount;

    @Enumerated(EnumType.STRING)
    @NotNull
    private SeatReservationStatus status;

    @Enumerated(EnumType.STRING)
    private FailureReason failureReason;

    @NotNull
    private Instant expiresAt;
    @NotNull
    private Instant createdAt;
    @NotNull
    private Instant updatedAt;

    @Transient
    private boolean isNew = true;

    private SeatReservation(BookingCreatedEvent booking, SeatReservationStatus status, FailureReason failureReason) {
        this.bookingId = booking.bookingId();
        this.showId = booking.showId();
        this.amount = booking.amount();
        this.expiresAt = booking.expiresAt();
        this.status = status;
        this.failureReason = failureReason;
    }

    /** Reservation of a booking whose seats are held until it is paid or expires. */
    public static SeatReservation locked(BookingCreatedEvent booking) {
        return new SeatReservation(booking, SeatReservationStatus.LOCKED, null);
    }

    /** Reservation of a booking that could not get its seats. */
    public static SeatReservation rejected(BookingCreatedEvent booking, FailureReason reason) {
        return new SeatReservation(booking, SeatReservationStatus.REJECTED, reason);
    }

    @Override
    public String getId() {
        return bookingId;
    }

    public boolean isLocked() {
        return status == SeatReservationStatus.LOCKED;
    }

    public void confirm() {
        status = SeatReservationStatus.CONFIRMED;
    }

    public void release(FailureReason reason) {
        status = SeatReservationStatus.RELEASED;
        failureReason = reason;
    }

    /** Event that announces the current status to the other services. */
    public SeatReservationEvent toEvent() {
        return new SeatReservationEvent(bookingId, status, amount, failureReason);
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
