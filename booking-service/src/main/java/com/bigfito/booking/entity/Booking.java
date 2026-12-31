package com.bigfito.booking.entity;

import com.bigfito.events.FailureReason;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Booking of one or more seats. It is always created as PENDING and changes only through
 * {@link #confirm()} and {@link #fail(FailureReason)}.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Public identifier: the bookingId of the events and the reservationId of the API. */
    @NotBlank
    @Size(max = 36)
    private String bookingCode;
    @NotBlank
    @Size(max = 64)
    private String showId;
    @NotBlank
    @Size(max = 64)
    private String userId;
    @Positive
    private long amount;

    @ElementCollection
    @CollectionTable(name = "booking_seat", joinColumns = @JoinColumn(name = "booking_id"))
    @OrderColumn(name = "seat_order")
    @Column(name = "seat_id")
    @NotEmpty
    private List<@NotBlank @Size(max = 16) String> seatIds = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @NotNull
    private BookingStatus status;

    @Enumerated(EnumType.STRING)
    private FailureReason failureReason;

    @NotNull
    private Instant createdAt;
    @NotNull
    private Instant expiresAt;

    @Version
    private Long version;

    /**
     * Creates a PENDING booking with a new booking code.
     *
     * @param seatIds    requested seats: repeated ones are dropped, keeping the order
     * @param expiration time the saga has to confirm the booking
     */
    public Booking(String showId, String userId, List<String> seatIds, long amount, Duration expiration) {
        this.bookingCode = UUID.randomUUID().toString();
        this.showId = showId;
        this.userId = userId;
        this.seatIds = new ArrayList<>(seatIds.stream().distinct().toList());
        this.amount = amount;
        this.status = BookingStatus.PENDING;
        this.createdAt = Instant.now();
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
        this.status = BookingStatus.CONFIRMED;
    }

    /**
     * @throws IllegalStateException if the booking already finished
     */
    public void fail(FailureReason reason) {
        requirePending();
        this.failureReason = Objects.requireNonNull(reason, "A failed booking needs a reason");
        this.status = BookingStatus.FAILED;
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("Booking " + bookingCode + " already finished as " + status);
        }
    }
}
