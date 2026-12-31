package com.bigfito.showcase;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.showcase.application.BookingOutcome;
import com.bigfito.showcase.application.port.BookingGateway;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.kafka.KafkaContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

/**
 * Runs the service against a real Kafka. The test publishes the events that the other services would publish.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "app.booking-api.password=test-only")
class ShowcaseIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @TestConfiguration(proxyBeanMethods = false)
    static class Containers {

        @Bean
        @ServiceConnection
        KafkaContainer kafka() {
            return new KafkaContainer("apache/kafka:4.3.2");
        }
    }

    @Autowired
    private KafkaContainer kafka;
    @Autowired
    private KafkaListenerEndpointRegistry listeners;
    @MockitoBean
    private BookingGateway bookingGateway;
    @LocalServerPort
    private int port;

    private final HttpClient browser = HttpClient.newHttpClient();
    private final String bookingId = UUID.randomUUID().toString();

    @Test
    @DisplayName("The events of the services reach the browser one by one, until the booking is confirmed")
    void streamsTheWholeSaga() throws Exception {
        when(bookingGateway.outcomeOf(bookingId)).thenReturn(BookingOutcome.CONFIRMED);
        // The listeners start at the end of the topics, so they must be ready before the first event.
        listeners.getListenerContainers().forEach(listener -> ContainerTestUtils.waitForAssignment(listener, 3));

        KafkaTemplate<String, Object> services = new KafkaTemplate<>(servicesProducer());
        // An event that this service cannot read must not stop the next ones.
        services.send(MOVIE_BOOKING_EVENTS_TOPIC, bookingId, Map.of("unknown", true)).get(10, TimeUnit.SECONDS);
        services.send(MOVIE_BOOKING_EVENTS_TOPIC, bookingId, new BookingCreatedEvent(UUID.fromString(bookingId), "someone",
                "SHOW_101", List.of("A1"), 1000, Instant.now())).get(10, TimeUnit.SECONDS);
        await().atMost(TIMEOUT).until(() -> get("").statusCode() == 200);
        CompletableFuture<String> events = CompletableFuture.supplyAsync(() -> get("/events").body());

        services.send(SEAT_RESERVED_TOPIC, bookingId,
                new SeatReservationEvent(UUID.fromString(bookingId), SeatReservationStatus.LOCKED, 1000, null));
        services.send(PAYMENT_EVENTS_TOPIC, bookingId, new BookingPaymentEvent(UUID.fromString(bookingId), true, 1000));
        services.send(SEAT_RESERVED_TOPIC, bookingId,
                new SeatReservationEvent(UUID.fromString(bookingId), SeatReservationStatus.CONFIRMED, 1000, null));

        // The stream closes by itself when the saga ends.
        assertThat(events.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS))
                .endsWith("data: {\"steps\":5,\"finished\":true}\n\n");
        assertThat(get("/steps/5").body()).contains("Las tres tintas encajan", "Confirmada");
        assertThat(get("/steps/2").body()).contains("SeatReservationEvent en seat-reserved-topic");
    }

    private DefaultKafkaProducerFactory<String, Object> servicesProducer() {
        return new DefaultKafkaProducerFactory<>(
                Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()),
                new StringSerializer(), new JacksonJsonSerializer<>());
    }

    private HttpResponse<String> get(String path) {
        try {
            return browser.send(HttpRequest.newBuilder(
                    URI.create("http://localhost:%d/bookings/%s%s".formatted(port, bookingId, path))).build(),
                    BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
