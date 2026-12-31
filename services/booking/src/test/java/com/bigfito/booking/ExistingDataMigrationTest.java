package com.bigfito.booking;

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
    @DisplayName("Every booking keeps its data and its seats")
    void keepsTheBookings() {
        var database = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var jdbc = new JdbcTemplate(database);
        UUID confirmed = UUID.randomUUID();
        UUID failed = UUID.randomUUID();
        migrate(database, "2");
        jdbc.update("""
                insert into booking (booking_code, show_id, user_id, amount, status, failure_reason,
                                     created_at, expires_at, version)
                values (?, 's1', 'u1', 500, 'CONFIRMED', null, '2026-01-01Z', '2026-01-02Z', 1),
                       (?, 's1', 'u2', 900, 'FAILED', 'PAYMENT_DECLINED', '2026-01-03Z', '2026-01-04Z', 1)""",
                confirmed.toString(), failed.toString());
        jdbc.update("""
                insert into booking_seat (booking_id, seat_order, seat_id)
                select id, seat_order, seat from booking
                cross join (values (0, 'B2'), (1, 'A1')) as seats (seat_order, seat)
                where user_id = 'u1' or seat = 'B2'""");

        migrate(database, "latest");

        assertThat(jdbc.queryForList("""
                select concat_ws(' ', user_id, amount, status, failure_reason, updated_at = created_at,
                                 string_agg(seat_number, ',' order by seat_number))
                from booking join booking_seat using (booking_id)
                where booking_id = ? or booking_id = ?
                group by booking_id order by user_id""", String.class, confirmed, failed))
                .containsExactly("u1 500 CONFIRMED t A1,B2", "u2 900 FAILED PAYMENT_DECLINED t B2");
    }

    private static void migrate(DataSource database, String version) {
        Flyway.configure().dataSource(database).locations("classpath:db/migration").target(version).load().migrate();
    }
}
