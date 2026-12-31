package com.bigfito.inventory;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Migrates a database that already has data of the previous model. It does not need Spring or Kafka.
 */
@Testcontainers
class ExistingDataMigrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new TestcontainersConfiguration().postgres();

    @Test
    @DisplayName("Every seat keeps its status, and the demo ones get the reservation they did not have")
    void keepsTheSeats() {
        var database = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var jdbc = new JdbcTemplate(database);
        UUID bookingId = UUID.randomUUID();
        migrate(database, "2", "classpath:db/migration");
        // The demo seats as the previous version loaded them, and one bought by a booking.
        jdbc.update("""
                insert into seat_reservation (booking_id, show_id, amount, status, expires_at, created_at, updated_at)
                values (?, 'SHOW_101', 500, 'CONFIRMED', '2026-01-02Z', '2026-01-01Z', '2026-01-01Z')""",
                bookingId.toString());
        jdbc.update("""
                insert into seat_inventory (theater_id, show_id, seat_number, screen_id, status, current_booking_id,
                                            last_updated)
                values ('THEATER_1', 'SHOW_101', 'A1', 'SCREEN_1', 'RESERVED', ?, now()),
                       ('THEATER_1', 'SHOW_101', 'A2', 'SCREEN_1', 'AVAILABLE', null, now()),
                       ('THEATER_1', 'SHOW_101', 'A3', 'SCREEN_1', 'LOCKED', 'DEMO_BOOKING_A3', now()),
                       ('THEATER_1', 'SHOW_101', 'A4', 'SCREEN_1', 'RESERVED', 'DEMO_BOOKING_A4', now()),
                       ('THEATER_1', 'SHOW_101', 'A5', 'SCREEN_1', 'AVAILABLE', null, now())""",
                bookingId.toString());

        migrate(database, "latest", "classpath:db/migration", "classpath:db/demo");

        assertThat(jdbc.queryForList("""
                select concat_ws(' ', theater_id, screen_id, seat_number, s.status, r.status, r.amount,
                                 extract(year from r.expires_at))
                from seat_inventory s join show using (show_id)
                left join seat_reservation r on r.booking_id = s.current_booking_id
                where s.show_id = 'SHOW_101' order by seat_number""", String.class))
                .containsExactly("THEATER_1 SCREEN_1 A1 RESERVED CONFIRMED 500 2026",
                        "THEATER_1 SCREEN_1 A2 AVAILABLE",
                        "THEATER_1 SCREEN_1 A3 LOCKED LOCKED 1 9999",
                        "THEATER_1 SCREEN_1 A4 RESERVED CONFIRMED 1 9999",
                        "THEATER_1 SCREEN_1 A5 AVAILABLE");
        // The demo data runs after the migration: it adds the other shows and repeats nothing.
        assertThat(jdbc.queryForObject("select count(*) from seat_inventory", Integer.class)).isEqualTo(15);
        assertThat(jdbc.queryForObject("select count(*) from seat_reservation", Integer.class)).isEqualTo(7);
    }

    private static void migrate(DataSource database, String version, String... locations) {
        Flyway.configure().dataSource(database).locations(locations).target(version).load().migrate();
    }
}
