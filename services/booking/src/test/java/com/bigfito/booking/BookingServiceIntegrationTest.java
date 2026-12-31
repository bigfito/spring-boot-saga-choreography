package com.bigfito.booking;

import com.bigfito.booking.adapter.in.web.BookingResponse;
import com.bigfito.booking.application.port.BookingRepository;
import com.bigfito.booking.domain.Booking;
import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static com.bigfito.messaging.kafka.SagaTopics.DEAD_LETTER_SUFFIX;
import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "app.security.username=" + BookingServiceIntegrationTest.USERNAME,
        "app.security.password=" + BookingServiceIntegrationTest.PASSWORD,
        "app.outbox.poll-interval=100ms"})
@Import(TestcontainersConfiguration.class)
class BookingServiceIntegrationTest {

    static final String USERNAME = "test-client";
    static final String PASSWORD = "test-password";

    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    /** Every test message goes to the same partition, so they are processed in the order they are sent. */
    private static final int PARTITION = 0;

    @LocalServerPort
    private int port;
    @Autowired
    private KafkaContainer kafka;
    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private ProducerFactory<String, Object> producerFactory;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private JsonMapper jsonMapper;

    private RestTestClient client;

    @BeforeEach
    void setUp() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    @DisplayName("A new booking is PENDING and its event reaches Kafka")
    void createsAPendingBookingAndPublishesItsEvent() {
        String bookingId = createBooking();

        assertThat(findBooking(bookingId)).isEqualTo(new BookingResponse(bookingId, "PENDING", null));
        BookingCreatedEvent event = jsonMapper.readValue(
                awaitMessage(MOVIE_BOOKING_EVENTS_TOPIC, bookingId), BookingCreatedEvent.class);
        assertThat(event.bookingId()).hasToString(bookingId);
        assertThat(event.showId()).isEqualTo("show-1");
        assertThat(event.userId()).isEqualTo("user-1");
        assertThat(event.seatIds()).containsExactly("B2", "A1");
        assertThat(event.amount()).isEqualTo(500);
        Booking stored = storedBooking(bookingId);
        assertThat(Duration.between(stored.getCreatedAt(), event.expiresAt()))
                .isCloseTo(Duration.ofMinutes(2), Duration.ofMillis(1));
    }

    @ParameterizedTest
    @CsvSource({
            "CONFIRMED, ,                  CONFIRMED",
            "REJECTED,  SEATS_UNAVAILABLE, FAILED",
            "RELEASED,  PAYMENT_DECLINED,  FAILED"
    })
    void appliesTheOutcomeOfTheSaga(SeatReservationStatus status, FailureReason reason, String expectedStatus) {
        String bookingId = createBooking();

        send(bookingId, SeatReservationStatus.LOCKED, null);
        send(bookingId, status, reason);

        awaitStatus(bookingId, expectedStatus);
        assertThat(findBooking(bookingId).failureReason()).isEqualTo(reason == null ? null : reason.name());
    }

    @Test
    @DisplayName("Repeated, late and unknown events change nothing")
    void ignoresEventsThatDoNotApply() {
        String bookingId = createBooking();
        send(bookingId, SeatReservationStatus.CONFIRMED, null);
        awaitStatus(bookingId, "CONFIRMED");
        Long version = storedBooking(bookingId).getVersion();

        send(bookingId, SeatReservationStatus.CONFIRMED, null);
        send(bookingId, SeatReservationStatus.RELEASED, FailureReason.BOOKING_EXPIRED);
        send(UUID.randomUUID().toString(), SeatReservationStatus.CONFIRMED, null);
        awaitPreviousMessagesProcessed();

        assertThat(findBooking(bookingId)).isEqualTo(new BookingResponse(bookingId, "CONFIRMED", null));
        assertThat(storedBooking(bookingId).getVersion()).isEqualTo(version);
    }

    @Test
    @DisplayName("An unreadable message goes to the dead letter topic and does not block the next one")
    void movesAnUnreadableMessageToTheDeadLetterTopic() {
        String key = UUID.randomUUID().toString();

        sendText(key, "not json");
        awaitPreviousMessagesProcessed();

        assertThat(awaitMessage(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX, key)).isEqualTo("not json");
    }

    @Test
    @DisplayName("A failure without a reason breaks the contract: it goes to the dead letter topic")
    void movesAnInvalidEventToTheDeadLetterTopic() {
        String bookingId = createBooking();

        send(bookingId, SeatReservationStatus.REJECTED, null);
        awaitPreviousMessagesProcessed();

        assertThat(awaitMessage(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX, bookingId)).contains("REJECTED");
        assertThat(findBooking(bookingId).status()).isEqualTo("PENDING");
    }

    @Test
    void neverStoresAnInvalidBooking() {
        var booking = new Booking("show-1", " ", List.of("A1"), 0, Duration.ofMinutes(1));

        assertThatThrownBy(() -> bookingRepository.save(booking))
                .hasStackTraceContaining("userId").hasStackTraceContaining("amount");
    }

    @Test
    void healthAndDocumentationArePublicButTheApiIsNot() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
        client.get().uri("/actuator/info").exchange().expectStatus().isOk();
        client.get().uri("/swagger-ui/index.html").exchange().expectStatus().isOk();
        client.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.components.securitySchemes.basicAuth.scheme").isEqualTo("basic");
        client.get().uri("/booking-service/bookings/any").exchange().expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("The API documentation declares the errors and the required fields")
    void documentationDeclaresErrorsAndRequiredFields() {
        String book = "$.paths['/booking-service/bookSeat'].post.responses";
        String find = "$.paths['/booking-service/bookings/{reservationId}'].get.responses";
        String errorSchema = ".content['application/problem+json'].schema.$ref";
        String apiError = "#/components/schemas/ApiError";
        client.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath(book + ".keys()").value(codes -> assertThat(codes)
                        .asInstanceOf(InstanceOfAssertFactories.collection(String.class))
                        .containsExactlyInAnyOrder("202", "400", "401", "500"))
                .jsonPath(find + ".keys()").value(codes -> assertThat(codes)
                        .asInstanceOf(InstanceOfAssertFactories.collection(String.class))
                        .containsExactlyInAnyOrder("200", "400", "401", "404", "500"))
                .jsonPath(book + "['400']" + errorSchema).isEqualTo(apiError)
                .jsonPath(find + "['404']" + errorSchema).isEqualTo(apiError)
                .jsonPath(book + "['202'].content").exists()
                .jsonPath(find + "['200'].content").exists()
                .jsonPath(book + "['401'].content").doesNotExist()
                .jsonPath("$.components.schemas.BookingRequest.required").value(fields -> assertThat(fields)
                        .asInstanceOf(InstanceOfAssertFactories.collection(String.class))
                        .containsExactlyInAnyOrder("showId", "seatIds", "userId", "amount"));
    }

    private String createBooking() {
        BookingResponse response = client.post().uri("/booking-service/bookSeat")
                .headers(headers -> headers.setBasicAuth(USERNAME, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"showId": "show-1", "seatIds": ["B2", "A1", "B2"], "userId": "user-1", "amount": 500}""")
                .exchange()
                .expectStatus().isAccepted()
                .expectBody(BookingResponse.class).returnResult().getResponseBody();
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("PENDING");
        return response.reservationId();
    }

    private BookingResponse findBooking(String bookingId) {
        return client.get().uri("/booking-service/bookings/{id}", bookingId)
                .headers(headers -> headers.setBasicAuth(USERNAME, PASSWORD))
                .exchange()
                .expectStatus().isOk()
                .expectBody(BookingResponse.class).returnResult().getResponseBody();
    }

    private Booking storedBooking(String bookingId) {
        return bookingRepository.findById(UUID.fromString(bookingId)).orElseThrow();
    }

    private void awaitStatus(String bookingId, String status) {
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(findBooking(bookingId).status()).isEqualTo(status));
    }

    /** Sends a valid message after the previous ones: when it takes effect, all of them were processed. */
    private void awaitPreviousMessagesProcessed() {
        String bookingId = createBooking();
        send(bookingId, SeatReservationStatus.CONFIRMED, null);
        awaitStatus(bookingId, "CONFIRMED");
    }

    private void send(String bookingId, SeatReservationStatus status, FailureReason reason) {
        kafkaTemplate.send(SEAT_RESERVED_TOPIC, PARTITION, bookingId,
                new SeatReservationEvent(UUID.fromString(bookingId), status, 500, reason)).join();
    }

    private void sendText(String key, String text) {
        var textTemplate = new KafkaTemplate<>(producerFactory,
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class));
        textTemplate.send(SEAT_RESERVED_TOPIC, PARTITION, key, text).join();
    }

    /** Reads the topic from the beginning until it finds the message with that key. */
    private String awaitMessage(String topic, String key) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, UUID.randomUUID().toString(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            return await().atMost(TIMEOUT).until(() -> pollMessage(consumer, key), Objects::nonNull);
        }
    }

    private static String pollMessage(KafkaConsumer<String, String> consumer, String key) {
        for (var message : consumer.poll(Duration.ofMillis(200))) {
            if (key.equals(message.key())) {
                return message.value();
            }
        }
        return null;
    }
}
