package com.bigfito.payment;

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
    @DisplayName("Every payment keeps its data")
    void keepsThePayments() {
        var database = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var jdbc = new JdbcTemplate(database);
        UUID bookingId = UUID.randomUUID();
        migrate(database, "2");
        jdbc.update("insert into payment values (?, 500, 'REFUNDED', '2026-01-01Z', '2026-01-02Z')",
                bookingId.toString());

        migrate(database, "latest");

        assertThat(jdbc.queryForObject("""
                select concat_ws(' ', amount, status, updated_at - created_at) from payment where booking_id = ?""",
                String.class, bookingId)).isEqualTo("500 REFUNDED 1 day");
    }

    private static void migrate(DataSource database, String version) {
        Flyway.configure().dataSource(database).locations("classpath:db/migration").target(version).load().migrate();
    }
}
