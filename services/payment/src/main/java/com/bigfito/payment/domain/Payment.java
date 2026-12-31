package com.bigfito.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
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
 * Payment of a booking. There is at most one per booking.
 * <p>
 * The id is assigned by the application, so Spring Data cannot tell a new payment from a stored one and would
 * overwrite the existing row. {@link Persistable} makes {@code save} insert a new payment, and the primary key
 * rejects a duplicate.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment implements Persistable<String> {

    @Id
    @NotBlank
    @Size(max = 64)
    private String bookingId;
    @Positive
    private long amount;
    @Enumerated(EnumType.STRING)
    @NotNull
    private PaymentStatus status;
    @NotNull
    private Instant createdAt;
    @NotNull
    private Instant updatedAt;

    @Transient
    @Getter(AccessLevel.NONE)
    private boolean stored;

    public Payment(String bookingId, long amount, PaymentStatus status) {
        this.bookingId = bookingId;
        this.amount = amount;
        this.status = status;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void markRefunded() {
        this.status = PaymentStatus.REFUNDED;
        this.updatedAt = Instant.now();
    }

    @Override
    public String getId() {
        return bookingId;
    }

    @Override
    public boolean isNew() {
        return !stored;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        this.stored = true;
    }
}
