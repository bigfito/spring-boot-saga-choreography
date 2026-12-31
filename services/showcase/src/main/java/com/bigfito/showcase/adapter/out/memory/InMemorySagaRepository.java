package com.bigfito.showcase.adapter.out.memory;

import com.bigfito.showcase.application.port.SagaRepository;
import com.bigfito.showcase.domain.Saga;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Keeps the latest sagas in memory. They are only for watching, so losing them when the service stops is fine.
 */
@Repository
public class InMemorySagaRepository implements SagaRepository {

    static final int MAX_SAGAS = 1_000;

    private final Map<String, Saga> sagas = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Saga> eldest) {
            return size() > MAX_SAGAS;
        }
    };

    @Override
    public synchronized Optional<Saga> findById(String bookingId) {
        return Optional.ofNullable(sagas.get(bookingId));
    }

    @Override
    public synchronized List<Saga> findFollowedWaitingForBooking() {
        return sagas.values().stream().filter(saga -> saga.followed() && saga.isWaitingForBooking()).toList();
    }

    @Override
    public synchronized Saga update(String bookingId, UnaryOperator<Saga> change) {
        Saga updated = change.apply(sagas.getOrDefault(bookingId, Saga.unknown(bookingId)));
        sagas.put(bookingId, updated);
        return updated;
    }
}
