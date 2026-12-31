package com.bigfito.inventory.adapter.out.messaging;

import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.inventory.domain.ReservationFailureReason;
import com.bigfito.inventory.domain.ReservationStatus;
import com.bigfito.inventory.domain.SeatReservation;
import com.bigfito.messaging.outbox.OutboxPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxSeatReservationEventPublisherTest {

    private static final UUID BOOKING_ID = UUID.randomUUID();

    @Mock
    private OutboxPublisher outboxPublisher;
    @InjectMocks
    private OutboxSeatReservationEventPublisher publisher;

    @ParameterizedTest
    @EnumSource(ReservationStatus.class)
    @DisplayName("Maps every domain reservation status to the matching contract status")
    void translatesEveryReservationStatus(ReservationStatus status) {
        assertThat(OutboxSeatReservationEventPublisher.toContractStatus(status))
                .isEqualTo(SeatReservationStatus.valueOf(status.name()));
    }

    @ParameterizedTest
    @EnumSource(ReservationFailureReason.class)
    @DisplayName("Maps every domain failure reason to the matching contract reason")
    void translatesEveryFailureReason(ReservationFailureReason reason) {
        assertThat(OutboxSeatReservationEventPublisher.toContractReason(reason))
                .isEqualTo(FailureReason.valueOf(reason.name()));
    }

    @Test
    @DisplayName("Publishes a LOCKED reservation without a failure reason")
    void publishesLockedReservation() {
        SeatReservation locked = SeatReservation.locked(BOOKING_ID, "show-1", 500, Instant.now());

        publisher.publish(locked);

        verify(outboxPublisher).publish(SEAT_RESERVED_TOPIC, BOOKING_ID.toString(),
                new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.LOCKED, 500, null));
    }

    @Test
    @DisplayName("Publishes a REJECTED reservation with its translated failure reason")
    void publishesRejectedReservation() {
        SeatReservation rejected = SeatReservation.rejected(BOOKING_ID, "show-1", 500, Instant.now(),
                ReservationFailureReason.SEATS_UNAVAILABLE);

        publisher.publish(rejected);

        verify(outboxPublisher).publish(SEAT_RESERVED_TOPIC, BOOKING_ID.toString(),
                new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.REJECTED, 500, FailureReason.SEATS_UNAVAILABLE));
    }
}
