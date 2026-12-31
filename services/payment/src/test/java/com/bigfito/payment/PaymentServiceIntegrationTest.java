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
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.bigfito.messaging.kafka.SagaTopics.DEAD_LETTER_SUFFIX;
import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * Runs the service against real PostgreSQL and Kafka. Each test uses its own booking, so they do not affect each other.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class PaymentServiceIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final long AMOUNT = 500;
    private static final long AMOUNT_OVER_LIMIT = 2_001;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private ProducerFactory<Object, Object> producerFactory;
    @Autowired
    private ConsumerFactory<Object, Object> consumerFactory;
    @Autowired
    private SpringDataPaymentRepository paymentRepository;
    @Autowired
    private OutboxRepository outboxRepository;
    @Autowired
    private JsonMapper jsonMapper;
    @LocalServerPort
    private int port;

    private final UUID bookingId = UUID.randomUUID();
    private Consumer<String, String> topicReader;

    @BeforeEach
    void openTopicReader() {
        Map<String, Object> properties = new HashMap<>(consumerFactory.getConfigurationProperties());
        // The group of the service, only to look at its progress: the reader never joins it nor commits offsets.
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "payment-event-group");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        topicReader = new DefaultKafkaConsumerFactory<>(properties, new StringDeserializer(), new StringDeserializer())
                .createConsumer();
    }

    @AfterEach
    void closeTopicReader() {
        topicReader.close();
    }

    @Test
    @DisplayName("LOCKED charges the booking and publishes a single event with the booking id as key")
    void chargesAndPublishesOnce() {
        send(SeatReservationStatus.LOCKED, AMOUNT);

        awaitEverythingProcessed();
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(publishedPayments()).containsExactly(new BookingPaymentEvent(bookingId, true, AMOUNT));
    }

    @Test
    @DisplayName("A repeated LOCKED does not charge or publish again")
    void repeatedLockedIsIgnored() {
        send(SeatReservationStatus.LOCKED, AMOUNT);
        awaitEverythingProcessed();
        Payment charged = payment();

        send(SeatReservationStatus.LOCKED, AMOUNT);

        awaitEverythingProcessed();
        assertThat(payment()).usingRecursiveComparison().isEqualTo(charged);
        assertThat(publishedPayments()).hasSize(1);
    }

    @Test
    @DisplayName("An amount over the limit publishes a declined payment")
    void declinesOverTheLimit() {
        send(SeatReservationStatus.LOCKED, AMOUNT_OVER_LIMIT);

        awaitEverythingProcessed();
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(publishedPayments()).containsExactly(new BookingPaymentEvent(bookingId, false, AMOUNT_OVER_LIMIT));
    }

    @Test
    @DisplayName("RELEASED refunds a charged booking only once")
    void refundsOnce() {
        send(SeatReservationStatus.LOCKED, AMOUNT);
        send(SeatReservationStatus.RELEASED, AMOUNT);
        awaitEverythingProcessed();
        Payment refunded = payment();
        assertThat(refunded.getStatus()).isEqualTo(PaymentStatus.REFUNDED);

        send(SeatReservationStatus.RELEASED, AMOUNT);

        awaitEverythingProcessed();
        assertThat(payment()).usingRecursiveComparison().isEqualTo(refunded);
        assertThat(publishedPayments()).hasSize(1);
    }

    @Test
    @DisplayName("RELEASED without a payment blocks a LOCKED replayed later")
    void releasedBlocksLaterCharge() {
        send(SeatReservationStatus.RELEASED, AMOUNT);
        send(SeatReservationStatus.LOCKED, AMOUNT);

        awaitEverythingProcessed();
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(publishedPayments()).isEmpty();
    }

    @Test
    @DisplayName("An unreadable message goes to the dead letter topic and the next one is processed")
    void unreadableMessageDoesNotBlockTheNextOne() {
        String unreadable = "not a json: " + bookingId;
        sendRaw(unreadable);
        send(SeatReservationStatus.LOCKED, AMOUNT); // Same key, so it waits behind the unreadable one.

        awaitEverythingProcessed();
        assertThat(messagesOfBooking(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX))
                .extracting(ConsumerRecord::value).containsExactly(unreadable);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @Test
    @DisplayName("An event with an invalid amount goes to the dead letter topic and is not charged")
    void invalidEventIsNotCharged() {
        send(SeatReservationStatus.LOCKED, 0);

        awaitEverythingProcessed();
        assertThat(messagesOfBooking(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX)).hasSize(1);
        assertThat(paymentRepository.existsById(bookingId)).isFalse();
        assertThat(publishedPayments()).isEmpty();
    }

    @Test
    @DisplayName("An event whose booking id is not a UUID goes to the dead letter topic and is not charged")
    void bookingIdThatIsNotAUuidIsNotCharged() {
        long paymentsBefore = paymentRepository.count();
        String event = """
                {"bookingId": "not-a-uuid-%s", "status": "LOCKED", "amount": 500}""".formatted(bookingId);
        var message = new ProducerRecord<Object, Object>(SEAT_RESERVED_TOPIC, bookingId.toString(), event);
        message.headers().add("__TypeId__", SeatReservationEvent.class.getName().getBytes(StandardCharsets.UTF_8));
        textTemplate().send(message).join();

        awaitEverythingProcessed();
        assertThat(messagesOfBooking(SEAT_RESERVED_TOPIC + DEAD_LETTER_SUFFIX))
                .extracting(ConsumerRecord::value).containsExactly(event);
        assertThat(paymentRepository.count()).isEqualTo(paymentsBefore);
    }

    @Test
    void neverStoresAnInvalidPayment() {
        assertThatThrownBy(() -> paymentRepository.save(new Payment(bookingId, -1, null)))
                .hasStackTraceContaining("amount").hasStackTraceContaining("status");
    }

    @Test
    @DisplayName("Saving a second payment for a booking fails instead of overwriting the first one")
    void neverOverwritesAPayment() {
        paymentRepository.save(new Payment(bookingId, AMOUNT, PaymentStatus.COMPLETED));

        assertThatThrownBy(() -> paymentRepository.save(new Payment(bookingId, AMOUNT, PaymentStatus.CANCELLED)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @Test
    @DisplayName("The health endpoint is UP")
    void healthIsUp() {
        RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
                .get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    private void send(SeatReservationStatus status, long amount) {
        FailureReason reason = status == SeatReservationStatus.RELEASED ? FailureReason.BOOKING_EXPIRED : null;
        kafkaTemplate.send(SEAT_RESERVED_TOPIC, bookingId.toString(), new SeatReservationEvent(bookingId, status, amount, reason))
                .join();
    }

    private void sendRaw(String message) {
        textTemplate().send(SEAT_RESERVED_TOPIC, bookingId.toString(), message).join();
    }

    private KafkaTemplate<Object, Object> textTemplate() {
        return new KafkaTemplate<>(producerFactory,
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class));
    }

    private Payment payment() {
        return paymentRepository.findById(bookingId).orElseThrow();
    }

    /** Waits until the listener has handled every message and the outbox has sent every event. */
    private void awaitEverythingProcessed() {
        Map<TopicPartition, Long> endOffsets = topicReader.endOffsets(partitionsOf(SEAT_RESERVED_TOPIC));
        await().atMost(TIMEOUT).untilAsserted(() -> {
            assertThat(processedOffsets(endOffsets.keySet())).isEqualTo(endOffsets);
            assertThat(outboxRepository.count()).isZero();
        });
    }

    private Map<TopicPartition, Long> processedOffsets(Set<TopicPartition> partitions) {
        Map<TopicPartition, OffsetAndMetadata> committed = topicReader.committed(partitions);
        return partitions.stream().collect(Collectors.toMap(partition -> partition,
                partition -> committed.get(partition) == null ? 0L : committed.get(partition).offset()));
    }

    private List<BookingPaymentEvent> publishedPayments() {
        List<ConsumerRecord<String, String>> messages = messagesOfBooking(PAYMENT_EVENTS_TOPIC);
        assertThat(messages).allSatisfy(message -> assertThat(message.key()).isEqualTo(bookingId.toString()));
        return messages.stream()
                .map(message -> jsonMapper.readValue(message.value(), BookingPaymentEvent.class))
                .toList();
    }

    /** Reads the whole topic. Searches the content and not the key, to also find messages sent without a key. */
    private List<ConsumerRecord<String, String>> messagesOfBooking(String topic) {
        List<TopicPartition> partitions = partitionsOf(topic);
        topicReader.assign(partitions);
        topicReader.seekToBeginning(partitions);
        Map<TopicPartition, Long> endOffsets = topicReader.endOffsets(partitions);
        List<ConsumerRecord<String, String>> messages = new ArrayList<>();
        while (partitions.stream().anyMatch(p -> topicReader.position(p) < endOffsets.get(p))) {
            for (ConsumerRecord<String, String> message : topicReader.poll(Duration.ofMillis(200))) {
                if (message.value().contains(bookingId.toString())) {
                    messages.add(message);
                }
            }
        }
        return messages;
    }

    private List<TopicPartition> partitionsOf(String topic) {
        return topicReader.partitionsFor(topic).stream()
                .map(info -> new TopicPartition(topic, info.partition()))
                .toList();
    }
}
