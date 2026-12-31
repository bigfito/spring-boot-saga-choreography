package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.application.SagaChanged;
import com.bigfito.showcase.domain.Saga;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Tells the open pages, with Server-Sent Events, that their saga has moved on.
 */
@Component
@Slf4j
public class SagaStream {

    /** Longer than the two minutes a saga can take. The browser connects again by itself after it. */
    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    /** What the browser receives. */
    record Progress(int steps, boolean finished) {
    }

    SseEmitter open(String bookingId, Supplier<Saga> currentSaga) {
        var emitter = new SseEmitter(TIMEOUT.toMillis());
        emitter.onCompletion(() -> remove(bookingId, emitter));
        emitter.onTimeout(emitter::complete);
        emitters.compute(bookingId, (_, open) -> {
            List<SseEmitter> updated = open == null ? new CopyOnWriteArrayList<>() : open;
            updated.add(emitter);
            return updated;
        });
        // Read after registering the page, so no step is lost in between.
        send(emitter, currentSaga.get());
        return emitter;
    }

    @EventListener
    public void onSagaChanged(SagaChanged event) {
        emitters.getOrDefault(event.saga().bookingId(), List.of()).forEach(emitter -> send(emitter, event.saga()));
    }

    private void send(SseEmitter emitter, Saga saga) {
        try {
            emitter.send(new Progress(saga.entries().size(), saga.isFinished()));
            if (saga.isFinished()) {
                emitter.complete();
            }
        } catch (IOException | IllegalStateException e) {
            log.debug("A page of booking {} was closed: {}", saga.bookingId(), e.getMessage());
            remove(saga.bookingId(), emitter);
        }
    }

    private void remove(String bookingId, SseEmitter emitter) {
        emitters.computeIfPresent(bookingId, (_, open) -> {
            open.remove(emitter);
            return open.isEmpty() ? null : open;
        });
    }
}
