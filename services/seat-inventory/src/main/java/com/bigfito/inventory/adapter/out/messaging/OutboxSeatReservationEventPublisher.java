package com.bigfito.inventory.adapter.out.messaging;

import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.inventory.application.port.SeatReservationEventPublisher;
import com.bigfito.inventory.domain.ReservationFailureReason;
import com.bigfito.inventory.domain.ReservationStatus;
import com.bigfito.inventory.domain.SeatReservation;
import com.bigfito.messaging.outbox.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;

/**
 * Translates seat reservation outcomes to contract events and stores them in the transactional outbox.
 */
@Component
@RequiredArgsConstructor
public class OutboxSeatReservationEventPublisher implements SeatReservationEventPublisher {

    private final OutboxPublisher outboxPublisher;

    @Override
    public void publish(SeatReservation reservation) {
        outboxPublisher.publish(SEAT_RESERVED_TOPIC, reservation.getBookingId().toString(), toEvent(reservation));
    }

    static SeatReservationEvent toEvent(SeatReservation reservation) {
        ReservationFailureReason reason = reservation.getFailureReason();
        return new SeatReservationEvent(
                reservation.getBookingId(),
                toContractStatus(reservation.getStatus()),
                reservation.getAmount(),
                reason == null ? null : toContractReason(reason));
    }

    static SeatReservationStatus toContractStatus(ReservationStatus status) {
        return switch (status) {
            case LOCKED -> SeatReservationStatus.LOCKED;
            case REJECTED -> SeatReservationStatus.REJECTED;
            case CONFIRMED -> SeatReservationStatus.CONFIRMED;
            case RELEASED -> SeatReservationStatus.RELEASED;
        };
    }

    static FailureReason toContractReason(ReservationFailureReason reason) {
        return switch (reason) {
            case SEATS_UNAVAILABLE -> FailureReason.SEATS_UNAVAILABLE;
            case PAYMENT_DECLINED -> FailureReason.PAYMENT_DECLINED;
            case BOOKING_EXPIRED -> FailureReason.BOOKING_EXPIRED;
        };
    }
}
