package io.github.surajkumarjha07.idempotency.autoconfigure.store;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.InMemoryIdempotencyStore;
import io.github.surajkumarjha07.idempotency.autoconfigure.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryIdempotencyStoreCleanupTest {

    private MutableClock clock;
    private InMemoryIdempotencyStore store;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-19T00:00:00Z"));
        store = new InMemoryIdempotencyStore(clock);
    }

    @Test
    void deletesExpiredInBatchesAndReturnsRealCounts() {
        for (int i = 0; i < 5; i++) store.tryAcquire("k" + i, "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(61));

        assertThat(store.deleteExpired(2)).isEqualTo(2);
        assertThat(store.deleteExpired(2)).isEqualTo(2);
        assertThat(store.deleteExpired(2)).isEqualTo(1);
        assertThat(store.deleteExpired(2)).isZero();
    }

    @Test
    void keepsRecordsThatAreNotExpired() {
        store.tryAcquire("old", "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(30));
        store.tryAcquire("fresh", "h", Duration.ofSeconds(60));
        clock.advance(Duration.ofSeconds(31)); // old expired, fresh still live

        assertThat(store.deleteExpired(10)).isEqualTo(1);
        assertThat(store.find("fresh")).isPresent();
    }

    @Test
    void renewedRecordIsNotDeleted() {
        store.tryAcquire("k", "h", Duration.ofSeconds(60));
        store.complete("k", "ok".getBytes(), Duration.ofMinutes(10));
        clock.advance(Duration.ofSeconds(61));

        assertThat(store.deleteExpired(10)).isZero();
        assertThat(store.find("k")).isPresent();
    }

    @Test
    void emptyStoreReturnsZero() {
        assertThat(store.deleteExpired(10)).isZero();
    }
}