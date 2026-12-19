package io.github.surajkumarjha07.idempotency_core.store;

import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IdempotencyStoreDefaultsTest {

    private static class MinimalStore implements IdempotencyStore {
        @Override public boolean tryAcquire(String key, String requestHash, Duration lockTtl) { return true; }
        @Override public Optional<IdempotencyRecord> find(String key) { return Optional.empty(); }
        @Override public void complete(String key, byte[] response, Duration ttl) { }
        @Override public void release(String key) { }
    }

    @Test
    void deleteExpiredDefaultsToZeroSoCustomStoresNeedNotImplementIt() {
        assertEquals(0, new MinimalStore().deleteExpired(500));
    }
}