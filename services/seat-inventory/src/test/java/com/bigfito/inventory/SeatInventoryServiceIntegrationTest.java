package com.bigfito.inventory;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.inventory.adapter.out.persistence.SpringDataSeatRepository;
import com.bigfito.inventory.application.DemoSeatService;
import com.bigfito.inventory.application.ReserveSeatsCommand;
import com.bigfito.inventory.application.SeatInventoryService;
import com.bigfito.inventory.domain.Seat;
import com.bigfito.messaging.outbox.OutboxRelay;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import javax.sql.DataSource;

import static com.bigfito.events.FailureReason.BOOKING_EXPIRED;
import static com.bigfito.events.FailureReason.PAYMENT_DECLINED;
import static com.bigfito.events.FailureReason.SEATS_UNAVAILABLE;
import static com.bigfito.events.SeatReservationStatus.CONFIRMED;
import static com.bigfito.events.SeatReservationStatus.LOCKED;
import static com.bigfito.events.SeatReservationStatus.REJECTED;
import static com.bigfito.events.SeatReservationStatus.RELEASED;
import static com.bigfito.messaging.kafka.SagaTopics.DEAD_LETTER_SUFFIX;
import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * Runs the service against a real PostgreSQL and Kafka. Every test uses its own show, so they are independent.
 * <p>
 * The scheduled jobs are practically disabled and called by hand: that way the outbox rows can be checked before
 * they are sent, and nothing expires in the middle of a test.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = {"app.outbox.poll-interval=1h", "app.reservation.expiry-check-interval=1h",
                "app.demo-seats.check-interval=1h"})
@Import({TestcontainersConfiguration.class, SeatInventoryServiceIntegrationTest.PublishedEvents.class})
class SeatInventoryServiceIntegrationTest {

    private static final long AMOUNT = 750;
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    private SeatInventoryService service;
    @Autowired
    private DemoSeatService demoSeatService;
    @Autowired
    private SpringDataSeatRepository seatRepository;
    @Autowired
    private OutboxRelay outboxRelay;
    @Autowired
    private PublishedEvents publishedEvents;
    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private JsonMapper jsonMapper;
    @Autowired
    private Flyway flyway;
    @Autowired
    private DataSource dataSource;
    @LocalServerPort
    private int port;

    private final String showId = "SHOW-" + UUID.randomUUID();
    private final UUID bookingId = newBookingId();

    @Test
    @DisplayName("Through Kafka: a paid booking ends with its seats RESERVED and publishes LOCKED and CONFIRMED")
    void paidBookingIsConfirmed() {
        createSeats("A1", "A2", "A3");

        kafkaTemplate.send(MOVIE_BOOKING_EVENTS_TOPIC, bookingId.toString(), bookingEvent(bookingId, "A1", "A2"));
        awaitPublished(event(LOCKED, null));
        assertThat(seatStatuses()).containsExactly("A1:LOCKED", "A2:LOCKED", "A3:AVAILABLE");

        kafkaTemplate.send(PAYMENT_EVENTS_TOPIC, bookingId.toString(), paymentEvent(true));
        awaitPublished(event(LOCKED, null), event(CONFIRMED, null));
        assertThat(seatStatuses()).containsExactly("A1:RESERVED", "A2:RESERVED", "A3:AVAILABLE");
        assertThat(reservationStatus(bookingId)).isEqualTo(CONFIRMED);
    }

    @Test
    @DisplayName("Through Kafka: invalid events go to the dead letter topics and change nothing")
    void invalidEventsChangeNothing() {
        createSeats("A1");
        UUID unpaidBooking = newBookingId();
        service.holdSeats(booking(unpaidBooking, "A1"));

        kafkaTemplate.send(MOVIE_BOOKING_EVENTS_TOPIC, bookingId.toString(), bookingEvent(bookingId));
        kafkaTemplate.send(PAYMENT_EVENTS_TOPIC, unpaidBooking.toString(), new BookingPaymentEvent(unpaidBooking, true, 0));

        await().atMost(TIMEOUT).untilAsserted(() ->
                assertThat(publishedEvents.deadLetterKeys()).contains(bookingId.toString(), unpaidBooking.toString()));
        assertThat(outbox(bookingId)).isEmpty();
        assertThat(reservationStatus(unpaidBooking)).isEqualTo(LOCKED);
        assertThat(seatStatuses()).containsExactly("A1:LOCKED");
    }

    @Test
    void neverStoresAnInvalidSeat() {
        var seat = new Seat(null, " ");

        assertThatThrownBy(() -> seatRepository.save(seat))
                .hasStackTraceContaining("seatNumber").hasStackTraceContaining("showId");
    }

    @Test
    @DisplayName("A declined payment gives the seats back")
    void declinedPaymentReleasesTheSeats() {
        createSeats("A1", "A2");
        service.holdSeats(booking(bookingId, "A1", "A2"));

        service.completeReservation(bookingId, false);

        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE", "A2:AVAILABLE");
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(RELEASED, PAYMENT_DECLINED));
    }

    @Test
    @DisplayName("A booking with a seat that does not exist is rejected and the other seats stay available")
    void missingSeatIsRejected() {
        createSeats("A1");

        service.holdSeats(booking(bookingId, "A1", "Z9"));

        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE");
        assertThat(reservationStatus(bookingId)).isEqualTo(REJECTED);
        assertThat(outbox(bookingId)).containsExactly(event(REJECTED, SEATS_UNAVAILABLE));
    }

    @Test
    @DisplayName("A duplicated booking changes nothing, neither while it is LOCKED nor after it is RELEASED")
    void duplicatedBookingIsIgnored() {
        createSeats("A1");
        ReserveSeatsCommand booking = booking(bookingId, "A1");
        service.holdSeats(booking);

        service.holdSeats(booking);
        assertThat(seatStatuses()).containsExactly("A1:LOCKED");
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null));

        service.completeReservation(bookingId, false);
        service.holdSeats(booking);
        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE");
        assertThat(reservationStatus(bookingId)).isEqualTo(RELEASED);
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(RELEASED, PAYMENT_DECLINED));
    }

    @Test
    @DisplayName("A duplicate processed at the same time fails on the primary key instead of overwriting the first one")
    void simultaneousDuplicateDoesNotOverwrite() {
        createSeats("A1");
        ReserveSeatsCommand booking = booking(bookingId, "A1");

        CompletableFuture<Void> duplicate = transaction.execute(status -> {
            service.holdSeats(booking);
            // The duplicate cannot see the reservation yet: it goes on and waits for the seat.
            return runAsyncUntilItWaitsForALock(() -> service.holdSeats(booking));
        });

        assertThatThrownBy(() -> duplicate.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS))
                .hasCauseInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("seat_reservation_pkey");
        assertThat(seatStatuses()).containsExactly("A1:LOCKED");
        assertThat(reservationStatus(bookingId)).isEqualTo(LOCKED);
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null));
    }

    @Test
    @DisplayName("A booking that arrives after its deadline is rejected")
    void expiredBookingIsRejected() {
        createSeats("A1");

        service.holdSeats(new ReserveSeatsCommand(bookingId, showId, List.of("A1"), AMOUNT,
                Instant.now().minusSeconds(1)));

        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE");
        assertThat(outbox(bookingId)).containsExactly(event(REJECTED, BOOKING_EXPIRED));
    }

    @Test
    @DisplayName("An expired lock is released once and a late payment is ignored")
    void expiredLockIsReleased() {
        createSeats("A1");
        service.holdSeats(booking(bookingId, "A1"));
        expire(bookingId);

        assertThat(service.releaseExpiredReservations()).isEqualTo(1);
        assertThat(service.releaseExpiredReservations()).isZero();
        service.completeReservation(bookingId, true);

        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE");
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(RELEASED, BOOKING_EXPIRED));
    }

    @Test
    @DisplayName("The expiry job skips a reservation that a payment event is changing")
    void paymentWinsTheRace() {
        createSeats("A1");
        service.holdSeats(booking(bookingId, "A1"));
        expire(bookingId);

        transaction.executeWithoutResult(status -> {
            service.completeReservation(bookingId, true);
            // Another connection, while the payment is not committed yet.
            assertThat(CompletableFuture.supplyAsync(service::releaseExpiredReservations)
                    .orTimeout(TIMEOUT.toSeconds(), TimeUnit.SECONDS).join()).isZero();
        });

        assertThat(service.releaseExpiredReservations()).isZero();
        assertThat(seatStatuses()).containsExactly("A1:RESERVED");
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(CONFIRMED, null));
    }

    @Test
    @DisplayName("A payment event waits for the expiry job that is releasing its reservation and then does nothing")
    void expiryWinsTheRace() throws Exception {
        createSeats("A1");
        service.holdSeats(booking(bookingId, "A1"));
        expire(bookingId);

        CompletableFuture<Void> latePayment = transaction.execute(status -> {
            assertThat(service.releaseExpiredReservations()).isEqualTo(1);
            return runAsyncUntilItWaitsForALock(() -> service.completeReservation(bookingId, true));
        });
        latePayment.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);

        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE");
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(RELEASED, BOOKING_EXPIRED));
    }

    @Test
    @DisplayName("Many simultaneous bookings of the same seat have exactly one winner")
    void concurrentBookingsHaveOneWinner() throws Exception {
        createSeats("A1");

        List<SeatReservationStatus> outcomes = bookTogether(20, i -> List.of("A1"));

        assertThat(outcomes).containsOnlyOnce(LOCKED);
        assertThat(outcomes.stream().filter(REJECTED::equals)).hasSize(19);
        assertThat(seatStatuses()).containsExactly("A1:LOCKED");
    }

    @Test
    @DisplayName("Bookings that overlap in a different order do not deadlock and never share a seat")
    void overlappingBookingsDoNotDeadlock() throws Exception {
        createSeats("A1", "A2", "A3", "A4");
        List<List<String>> requests = List.of(List.of("A1", "A2", "A3"), List.of("A3", "A2", "A1"),
                List.of("A4", "A3", "A2"), List.of("A2", "A4"));

        // A deadlock would make one of the bookings fail with an exception.
        List<SeatReservationStatus> outcomes = bookTogether(40, i -> requests.get(i % requests.size()));

        // Every request includes A2, so only one of them can win.
        assertThat(outcomes).containsOnlyOnce(LOCKED);
        assertThat(outcomes.stream().filter(REJECTED::equals)).hasSize(39);
    }

    @Test
    @DisplayName("Seats are always locked by id, whatever their number or position in the table")
    void seatsAreLockedInIdOrder() {
        createSeats("A3", "A1", "A2");
        // Updating the seat moves it to the end of the table, so a plain scan would not return it first.
        jdbc.update("update seat_inventory set updated_at = now() where show_id = ? and seat_number = 'A3'", showId);
        List<String> requested = List.of("A1", "A2", "A3");

        assertThat(lockedSeats(() -> seatRepository.findSeatsForUpdate(showId, requested)))
                .containsExactly("A3", "A1", "A2");

        service.holdSeats(booking(bookingId, "A1", "A2", "A3"));
        jdbc.update("update seat_inventory set updated_at = now() where show_id = ? and seat_number = 'A3'", showId);
        assertThat(lockedSeats(() -> seatRepository.findSeatsOfBookingsForUpdate(List.of(bookingId))))
                .containsExactly("A3", "A1", "A2");
    }

    @Test
    @DisplayName("A sold seat is on sale again after a while: its booking stays confirmed and nothing is announced")
    void soldSeatsAreReplenished() {
        createSeats("A1", "A2");
        service.holdSeats(booking(bookingId, "A1"));
        service.completeReservation(bookingId, true);

        assertThat(demoSeatService.replenish(List.of(showId), Instant.now().plusSeconds(1))).isZero();
        expire(bookingId);
        assertThat(demoSeatService.replenish(List.of(showId), Instant.now().minusSeconds(60))).isZero();
        assertThat(seatStatuses()).containsExactly("A1:RESERVED", "A2:AVAILABLE");

        assertThat(demoSeatService.replenish(List.of(showId), Instant.now().plusSeconds(1))).isEqualTo(1);
        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE", "A2:AVAILABLE");
        assertThat(reservationStatus(bookingId)).isEqualTo(CONFIRMED);
        assertThat(outbox(bookingId)).containsExactly(event(LOCKED, null), event(CONFIRMED, null));

        UUID nextBooking = newBookingId();
        service.holdSeats(booking(nextBooking, "A1"));
        assertThat(reservationStatus(nextBooking)).isEqualTo(LOCKED);
    }

    @Test
    @DisplayName("Only sold seats of the given shows are replenished")
    void otherSeatsAreNotReplenished() {
        createSeats("A1", "A2", "A3");
        service.holdSeats(booking(bookingId, "A1"));
        service.completeReservation(bookingId, true);
        expire(bookingId);
        service.holdSeats(booking(newBookingId(), "A2"));
        // Like the demo data: sold to a booking that never expires.
        UUID demoBooking = newBookingId();
        service.holdSeats(new ReserveSeatsCommand(demoBooking, showId, List.of("A3"), AMOUNT,
                Instant.parse("9999-12-31T00:00:00Z")));
        service.completeReservation(demoBooking, true);
        Instant later = Instant.now().plusSeconds(60);

        assertThat(demoSeatService.replenish(List.of("another show"), later)).isZero();
        assertThat(demoSeatService.replenish(List.of(), later)).isZero();
        assertThat(seatStatuses()).containsExactly("A1:RESERVED", "A2:LOCKED", "A3:RESERVED");

        assertThat(demoSeatService.replenish(List.of(showId), later)).isEqualTo(1);
        assertThat(seatStatuses()).containsExactly("A1:AVAILABLE", "A2:LOCKED", "A3:RESERVED");
    }

    @Test
    @DisplayName("The seats can be read over HTTP while a booking has them locked")
    void seatsCanBeReadWhileTheyAreLocked() {
        createSeats("A2", "A1");

        String seats = transaction.execute(status -> {
            service.holdSeats(booking(bookingId, "A1"));
            return get("/seat-inventory-service/shows/" + showId + "/seats");
        });

        // Not committed yet, so it still shows the previous status.
        assertThat(jsonMapper.readTree(seats).get("seats").valueStream()
                .map(seat -> seat.get("seatNumber").asString() + ":" + seat.get("status").asString()))
                .containsExactly("A2:AVAILABLE", "A1:AVAILABLE");
    }

    @Test
    @DisplayName("The demo seats are loaded, and loading them again neither duplicates nor resets them")
    void demoSeatsAreLoadedOnce() {
        assertThat(demoSeats()).isEqualTo(15);
        service.holdSeats(new ReserveSeatsCommand(bookingId, "SHOW_101", List.of("A1"), AMOUNT,
                Instant.now().plusSeconds(600)));
        service.completeReservation(bookingId, true);

        assertThat(flyway.migrate().migrationsExecuted).isZero();
        new ResourceDatabasePopulator(new ClassPathResource("db/demo/R__demo_seats.sql")).execute(dataSource);

        assertThat(demoSeats()).isEqualTo(15);
        assertThat(jdbc.queryForObject("select status from seat_inventory "
                + "where show_id = 'SHOW_101' and seat_number = 'A1'", String.class)).isEqualTo("RESERVED");
    }

    @Test
    @DisplayName("The seats that the demo sells from the start are never replenished nor released")
    void demoSoldSeatsStaySold() {
        Instant later = Instant.now().plusSeconds(60);

        assertThat(demoSeatService.replenish(List.of("SHOW_202"), later)).isZero();
        service.releaseExpiredReservations();

        assertThat(jdbc.queryForList("select seat_number || ':' || status from seat_inventory "
                + "where show_id = 'SHOW_202' and status <> 'AVAILABLE' order by seat_number", String.class))
                .containsExactly("B3:LOCKED", "B5:RESERVED");
    }

    @Test
    @DisplayName("The database rejects a seat of an unknown show or held by an unknown booking")
    void databaseProtectsTheRelations() {
        createSeats("A1");

        assertThatThrownBy(() -> jdbc.update("insert into seat_inventory (show_id, seat_number, status, updated_at) "
                + "values ('unknown', 'A1', 'AVAILABLE', now())")).hasMessageContaining("fk_seat_inventory_show");
        assertThatThrownBy(() -> jdbc.update("update seat_inventory set status = 'LOCKED', current_booking_id = ? "
                + "where show_id = ?", bookingId, showId)).hasMessageContaining("fk_seat_inventory_booking");
    }

    @Test
    @DisplayName("The demo seats can be turned off in a database that already loaded them")
    void demoSeatsCanBeTurnedOff() {
        Flyway withoutDemo = Flyway.configure().configuration(flyway.getConfiguration())
                .locations("classpath:db/migration").load();

        assertThat(withoutDemo.migrate().success).isTrue();
    }

    @Test
    @DisplayName("The health endpoint is UP")
    void healthIsUp() {
        assertThat(jsonMapper.readTree(get("/actuator/health")).get("status").asString()).isEqualTo("UP");
    }

    // ---- Actions ----

    private String get(String path) {
        return RestClient.create("http://localhost:" + port).get().uri(path).retrieve().body(String.class);
    }

    private List<SeatReservationStatus> bookTogether(int bookings, IntFunction<List<String>> seats)
            throws Exception {
        List<UUID> bookingIds = IntStream.range(0, bookings).mapToObj(i -> newBookingId()).toList();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < bookings; i++) {
            ReserveSeatsCommand booking = booking(bookingIds.get(i), seats.apply(i).toArray(String[]::new));
            tasks.add(() -> {
                service.holdSeats(booking);
                return null;
            });
        }
        for (Future<Void> result : runTogether(tasks)) {
            result.get();
        }
        return bookingIds.stream().map(this::reservationStatus).toList();
    }

    /** Starts every task at the same moment and waits for all of them. */
    private static <T> List<Future<T>> runTogether(List<Callable<T>> tasks) {
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<T>> results = tasks.stream().map(task -> executor.submit(() -> {
                start.await();
                return task.call();
            })).toList();
            start.countDown();
            return results;
        }
    }

    private CompletableFuture<Void> runAsyncUntilItWaitsForALock(Runnable action) {
        CompletableFuture<Void> result = CompletableFuture.runAsync(action);
        await().atMost(TIMEOUT).until(this::someoneIsWaitingForALock);
        return result;
    }

    private void createSeats(String... seatNumbers) {
        jdbc.update("insert into show (show_id, theater_id, screen_id) values (?, 'T1', 'S1')", showId);
        for (String seatNumber : seatNumbers) {
            jdbc.update("insert into seat_inventory (show_id, seat_number, status, updated_at) "
                    + "values (?, ?, 'AVAILABLE', now())", showId, seatNumber);
        }
    }

    private void expire(UUID bookingId) {
        jdbc.update("update seat_reservation set expires_at = now() - interval '1 second' where booking_id = ?",
                bookingId);
    }

    // ---- Checks ----

    private void awaitPublished(SeatReservationEvent... expected) {
        await().atMost(TIMEOUT).untilAsserted(() -> {
            outboxRelay.relayPendingEvents();
            assertThat(publishedEvents.of(bookingId)).containsExactly(expected);
        });
    }

    private List<String> seatStatuses() {
        return jdbc.queryForList("select seat_number || ':' || status from seat_inventory "
                + "where show_id = ? order by seat_number", String.class, showId);
    }

    private SeatReservationStatus reservationStatus(UUID bookingId) {
        return jdbc.queryForObject("select status from seat_reservation where booking_id = ?",
                SeatReservationStatus.class, bookingId);
    }

    private List<SeatReservationEvent> outbox(UUID bookingId) {
        return jdbc.queryForList("select payload from outbox_event where topic = ? and message_key = ? order by id",
                        String.class, SEAT_RESERVED_TOPIC, bookingId.toString()).stream()
                .map(payload -> jsonMapper.readValue(payload, SeatReservationEvent.class))
                .toList();
    }

    private List<String> lockedSeats(Supplier<List<Seat>> query) {
        return transaction.execute(status -> query.get().stream().map(Seat::getSeatNumber).toList());
    }

    private int demoSeats() {
        return jdbc.queryForObject("select count(*) from seat_inventory "
                + "where show_id in ('SHOW_101', 'SHOW_202', 'SHOW_303')", Integer.class);
    }

    private boolean someoneIsWaitingForALock() {
        return jdbc.queryForObject("select exists (select 1 from pg_locks where not granted)", Boolean.class);
    }

    // ---- Data ----

    private static UUID newBookingId() {
        return UUID.randomUUID();
    }

    private ReserveSeatsCommand booking(UUID bookingId, String... seats) {
        return new ReserveSeatsCommand(bookingId, showId, List.of(seats), AMOUNT, Instant.now().plusSeconds(600));
    }

    private BookingCreatedEvent bookingEvent(UUID bookingId, String... seats) {
        return new BookingCreatedEvent(bookingId, "user", showId, List.of(seats), AMOUNT,
                Instant.now().plusSeconds(600));
    }

    private BookingPaymentEvent paymentEvent(boolean paid) {
        return new BookingPaymentEvent(bookingId, paid, AMOUNT);
    }

    private SeatReservationEvent event(SeatReservationStatus status, FailureReason reason) {
        return new SeatReservationEvent(bookingId, status, AMOUNT, reason);
    }

    /** Plays the role of the other services: keeps what this one publishes in Kafka. */
    @TestConfiguration(proxyBeanMethods = false)
    static class PublishedEvents {

        private final List<SeatReservationEvent> events = new CopyOnWriteArrayList<>();
        private final List<String> deadLetterKeys = new CopyOnWriteArrayList<>();

        @KafkaListener(topics = SEAT_RESERVED_TOPIC, groupId = "integration-test-group")
        void receive(SeatReservationEvent event) {
            events.add(event);
        }

        @KafkaListener(topics = {MOVIE_BOOKING_EVENTS_TOPIC + DEAD_LETTER_SUFFIX, PAYMENT_EVENTS_TOPIC + DEAD_LETTER_SUFFIX},
                groupId = "integration-test-group")
        void receiveDeadLetter(ConsumerRecord<String, Object> message) {
            deadLetterKeys.add(message.key());
        }

        List<String> deadLetterKeys() {
            return deadLetterKeys;
        }

        List<SeatReservationEvent> of(UUID bookingId) {
            return events.stream().filter(event -> event.bookingId().equals(bookingId)).toList();
        }
    }
}
