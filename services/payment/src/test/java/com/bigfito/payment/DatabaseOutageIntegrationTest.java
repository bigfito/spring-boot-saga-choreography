package com.bigfito.payment;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.messaging.outbox.OutboxRepository;
import com.bigfito.payment.adapter.out.persistence.SpringDataPaymentRepository;
import com.bigfito.payment.domain.Payment;
import com.bigfito.payment.domain.PaymentStatus;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.TestSocketUtils;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.bigfito.events.SeatReservationStatus.LOCKED;
import static com.bigfito.events.SeatReservationStatus.RELEASED;
import static com.bigfito.messaging.kafka.SagaTopics.DEAD_LETTER_SUFFIX;
import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Kills PostgreSQL while events arrive and starts it again. The error policy is shared by the three services, so
 * testing it in one of them is enough. It has its own containers: an outage would break the tests that share them.
 */
@SpringBootTest(properties = {
        "app.outbox.poll-interval=100ms",
        // Fail fast instead of waiting 30 seconds for a connection on every attempt.
        "spring.datasource.hikari.connection-timeout=500"})
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class DatabaseOutageIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(45);
    private static final long AMOUNT = 500;
    /** Any other error is sent to the dead letter topic after these attempts: the first one and three retries. */
    private static final int ATTEMPTS_OF_OTHER_ERRORS = 4;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = postgresOnAFixedPort();
    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.3.2");

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private ConsumerFactory<Object, Object> consumerFactory;
    @Autowired
    private SpringDataPaymentRepository paymentRepository;
    @Autowired
    private OutboxRepository outboxRepository;

    @Test
    @DisplayName("Events that arrive while the database is down are processed in order when it is back")
    void eventsWaitForTheDatabase(CapturedOutput output) {
        UUID paidBefore = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        send(paidBefore, LOCKED);
        awaitStatus(paidBefore, PaymentStatus.COMPLETED);
        // An event sent but not yet deleted from the outbox would be sent twice.
        await().atMost(TIMEOUT).until(() -> outboxRepository.count() == 0);

        killDatabase();
        send(bookingId, LOCKED);
        send(bookingId, RELEASED);
        await().atMost(TIMEOUT).until(() -> attempts(output, bookingId) > ATTEMPTS_OF_OTHER_ERRORS);
        startDatabase();

        // In the opposite order the payment would be CANCELLED, and nothing would have been charged.
        awaitStatus(bookingId, PaymentStatus.REFUNDED);
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(messagesIn(PAYMENT_EVENTS_TOPIC))
                .containsExactlyInAnyOrder(new BookingPaymentEvent(paidBefore, true, AMOUNT),
                        new BookingPaymentEvent(bookingId, true, AMOUNT)));
        assertThat(messagesIn(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX)).isEmpty();
        assertThat(statusOf(paidBefore)).isEqualTo(PaymentStatus.COMPLETED);
    }

    /** With a random port, Docker would choose another one when the container starts again. */
    private static PostgreSQLContainer postgresOnAFixedPort() {
        var postgres = new PostgreSQLContainer("postgres:18.7");
        postgres.setPortBindings(List.of(
                "127.0.0.1:" + TestSocketUtils.findAvailableTcpPort() + ":" + PostgreSQLContainer.POSTGRESQL_PORT));
        return postgres;
    }

    private static void killDatabase() {
        POSTGRES.getDockerClient().killContainerCmd(POSTGRES.getContainerId()).exec();
    }

    private static void startDatabase() {
        POSTGRES.getDockerClient().startContainerCmd(POSTGRES.getContainerId()).exec();
    }

    private void send(UUID bookingId, SeatReservationStatus status) {
        FailureReason reason = status == RELEASED ? FailureReason.BOOKING_EXPIRED : null;
        kafkaTemplate.send(SEAT_RESERVED_TOPIC, bookingId.toString(),
                new SeatReservationEvent(bookingId, status, AMOUNT, reason)).join();
    }

    /** The listener logs each event before it needs the database. */
    private static long attempts(CapturedOutput output, UUID bookingId) {
        return output.getOut().lines()
                .filter(line -> line.contains("Received seat reservation LOCKED for booking " + bookingId))
                .count();
    }

    private void awaitStatus(UUID bookingId, PaymentStatus status) {
        await().atMost(TIMEOUT).ignoreExceptions().until(() -> statusOf(bookingId) == status);
    }

    private PaymentStatus statusOf(UUID bookingId) {
        return paymentRepository.findById(bookingId).map(Payment::getStatus).orElse(null);
    }

    private List<Object> messagesIn(String topic) {
        try (Consumer<Object, Object> reader = consumerFactory.createConsumer("outage-test", null)) {
            List<TopicPartition> partitions = reader.partitionsFor(topic).stream()
                    .map(info -> new TopicPartition(topic, info.partition())).toList();
            reader.assign(partitions);
            reader.seekToBeginning(partitions);
            Map<TopicPartition, Long> endOffsets = reader.endOffsets(partitions);
            List<Object> messages = new ArrayList<>();
            while (partitions.stream().anyMatch(partition -> reader.position(partition) < endOffsets.get(partition))) {
                reader.poll(Duration.ofMillis(200)).forEach(message -> messages.add(message.value()));
            }
            return messages;
        }
    }
}
