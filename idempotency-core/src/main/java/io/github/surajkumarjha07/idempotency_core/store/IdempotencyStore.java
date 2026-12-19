package io.github.surajkumarjha07.idempotency_core.store;

import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;

import java.time.Duration;
import java.util.Optional;

public interface IdempotencyStore {
    boolean tryAcquire(String key, String requestHash, Duration lockTtl);
    Optional<IdempotencyRecord> find(String key);
    void complete(String key, byte[] response, Duration ttl);
    void release(String key);
    default int deleteExpired(int batchSize) { return 0; };
}
