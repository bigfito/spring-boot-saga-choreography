package com.bigfito.showcase.adapter.out.memory;

import com.bigfito.showcase.domain.Saga;
import com.bigfito.showcase.domain.SagaEntry;
import com.bigfito.showcase.domain.SagaStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.bigfito.showcase.adapter.out.memory.InMemorySagaRepository.MAX_SAGAS;
import static org.assertj.core.api.Assertions.assertThat;

class InMemorySagaRepositoryTest {

    private final InMemorySagaRepository repository = new InMemorySagaRepository();

    @Test
    @DisplayName("The oldest saga is forgotten when there is no room for another one")
    void forgetsTheOldest() {
        for (int i = 0; i <= MAX_SAGAS; i++) {
            repository.update("b-" + i, saga -> saga);
        }

        assertThat(repository.findById("b-0")).isEmpty();
        assertThat(repository.findById("b-1")).isPresent();
        assertThat(repository.findById("b-" + MAX_SAGAS)).isPresent();
    }

    @Test
    @DisplayName("Only the decided sagas that somebody watches need the answer of booking-service")
    void findsFollowedAndDecided() {
        var sold = new SagaEntry(SagaStep.SEATS_SOLD, null);
        repository.update("followed", saga -> saga.follow().with(sold));
        repository.update("nobody-watches", saga -> saga.with(sold));
        repository.update("running", Saga::follow);

        assertThat(repository.findFollowedWaitingForBooking()).extracting(Saga::bookingId)
                .containsExactly("followed");
    }
}
