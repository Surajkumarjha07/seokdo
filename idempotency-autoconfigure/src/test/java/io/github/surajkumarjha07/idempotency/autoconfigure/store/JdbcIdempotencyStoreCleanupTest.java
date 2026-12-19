package io.github.surajkumarjha07.idempotency.autoconfigure.store;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.JdbcIdempotencyStore;
import io.github.surajkumarjha07.idempotency.autoconfigure.support.MutableClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JdbcIdempotencyStoreCleanupTest {

    private static DriverManagerDataSource dataSource;
    private JdbcTemplate jdbc;
    private MutableClock clock;
    private JdbcIdempotencyStore store;

    @BeforeAll
    static void createSchema() {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:idem_cleanup;DB_CLOSE_DELAY=-1", "sa", "");
        new ResourceDatabasePopulator(new ClassPathResource("idempotency/schema-h2.sql")).execute(dataSource);
    }

    @BeforeEach
    void setUp() {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM idempotency_record");
        clock = new MutableClock(Instant.parse("2026-12-19T00:00:00Z"));
        store = new JdbcIdempotencyStore(jdbc, clock, "idempotency_record");
    }

    private int rowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM idempotency_record", Integer.class);
    }

    @Test
    void deletesExpiredRowsInBatchesAndReturnsRealCounts() {
        for (int i = 0; i < 5; i++) store.tryAcquire("k" + i, "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(61));

        assertThat(store.deleteExpired(2)).isEqualTo(2);
        assertThat(store.deleteExpired(2)).isEqualTo(2);
        assertThat(store.deleteExpired(2)).isEqualTo(1);
        assertThat(store.deleteExpired(2)).isZero();
        assertThat(rowCount()).isZero();
    }

    @Test
    void keepsRowsThatAreNotExpired() {
        store.tryAcquire("old", "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(30));
        store.tryAcquire("fresh", "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(31));

        assertThat(store.deleteExpired(10)).isEqualTo(1);
        assertThat(rowCount()).isEqualTo(1);
        assertThat(store.find("fresh")).isPresent();
    }

    @Test
    void completedRecordWithLongTtlSurvivesTheSweep() {
        store.tryAcquire("k", "h", Duration.ofSeconds(60));
        store.complete("k", "ok".getBytes(), Duration.ofMinutes(10));
        clock.advance(Duration.ofSeconds(61));

        assertThat(store.deleteExpired(10)).isZero();
        assertThat(store.find("k")).isPresent();
    }

    @Test
    void findHidesExpiredRowButItStaysUntilSwept() {
        store.tryAcquire("k", "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(61));

        assertThat(store.find("k")).isEmpty();
        assertThat(rowCount()).isEqualTo(1);

        assertThat(store.deleteExpired(10)).isEqualTo(1);
        assertThat(rowCount()).isZero();
    }

    @Test
    void expiredKeyCanBeAcquiredAgain() {
        assertThat(store.tryAcquire("k", "h", Duration.ofSeconds(60))).isTrue();
        assertThat(store.tryAcquire("k", "h", Duration.ofSeconds(60))).isFalse();

        clock.advance(Duration.ofSeconds(61));
        assertThat(store.tryAcquire("k", "h", Duration.ofSeconds(60))).isTrue();
    }
}