package com.bigfito.booking.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Booking of one or more seats. It is always created as PENDING and changes only through
 * {@link #confirm()} and {@link #fail(BookingFailureReason)}.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

    /** Identifies the booking in the three services. It is the reservationId of the API. */
    @Id
    @NotNull
    private UUID bookingId;
    @NotBlank
    @Size(max = 64)
    private String showId;
    @NotBlank
    @Size(max = 64)
    private String userId;
    /** Whole credits, without decimals. */
    @Positive
    private long amount;

    @ElementCollection
    @CollectionTable(name = "booking_seat", joinColumns = @JoinColumn(name = "booking_id"))
    @Column(name = "seat_number")
    @NotEmpty
    private Set<@NotBlank @Size(max = 16) String> seatNumbers = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    @NotNull
    private BookingStatus status;

    @Enumerated(EnumType.STRING)
    private BookingFailureReason failureReason;

    @NotNull
    private Instant createdAt;
    @NotNull
    private Instant expiresAt;
    /** Creation, or the moment in which the booking was confirmed or failed. */
    @NotNull
    private Instant updatedAt;

    @Version
    private Long version;

    /**
     * Creates a PENDING booking with a new id.
     *
     * @param seatNumbers requested seats: repeated ones are dropped
     * @param expiration  time the saga has to confirm the booking
     */
    public Booking(String showId, String userId, List<String> seatNumbers, long amount, Duration expiration) {
        this.bookingId = UUID.randomUUID();
        this.showId = showId;
        this.userId = userId;
        this.seatNumbers = new LinkedHashSet<>(seatNumbers);
        this.amount = amount;
        this.status = BookingStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
        this.expiresAt = createdAt.plus(expiration);
    }

    public boolean isPending() {
        return status == BookingStatus.PENDING;
    }

    /**
     * @throws IllegalStateException if the booking already finished
     */
    public void confirm() {
        requirePending();
        finishAs(BookingStatus.CONFIRMED);
    }

    /**
     * @throws IllegalStateException if the booking already finished
     */
    public void fail(BookingFailureReason reason) {
        requirePending();
        this.failureReason = Objects.requireNonNull(reason, "A failed booking needs a reason");
        finishAs(BookingStatus.FAILED);
    }

    private void finishAs(BookingStatus outcome) {
        this.status = outcome;
        this.updatedAt = Instant.now();
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("Booking " + bookingId + " already finished as " + status);
        }
    }
}
