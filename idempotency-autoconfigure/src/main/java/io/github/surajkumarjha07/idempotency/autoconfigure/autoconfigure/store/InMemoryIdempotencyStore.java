package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store;

import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;
import io.github.surajkumarjha07.idempotency_core.enums.IdempotencyStatus;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryIdempotencyStore implements IdempotencyStore {
    private final ConcurrentHashMap<String, IdempotencyRecord> records = new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryIdempotencyStore() {
        this(Clock.systemUTC());
    }

    public InMemoryIdempotencyStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean tryAcquire(String key, String requestHash, Duration lockTtl) {
        Instant now = clock.instant();
        boolean[] acquired = {false};

        records.compute(key, (k, existing) -> {
            if (existing == null || existing.isExpired(now)) {
                acquired[0] = true;
                return new IdempotencyRecord(
                        k, IdempotencyStatus.IN_PROGRESS.name(), requestHash, null, now.plus(lockTtl)
                );
            }
            return existing;
        });

        return acquired[0];
    }

    @Override
    public Optional<IdempotencyRecord> find(String key) {
        Instant now = clock.instant();

        return Optional.ofNullable(records.get(key))
                .filter(record -> !record.isExpired(now));
    }

    @Override
    public void complete(String key, byte[] response, Duration ttl) {
        Instant expiresAt = clock.instant().plus(ttl);
        records.computeIfPresent(key, (k, existing) ->
            new IdempotencyRecord(
                    k, IdempotencyStatus.COMPLETED.name(), existing.requestHash(), response, expiresAt
            )
        );
    }

    @Override
    public void release(String key) {
        records.computeIfPresent(key, (k, existing) ->
                Objects.equals(existing.status(), IdempotencyStatus.IN_PROGRESS.name()) ? null : existing
        );
    }

    @Override
    public int deleteExpired(int batchSize) {
        Instant now = clock.instant();
        int removed = 0;

        var it = records.entrySet().iterator();
        while (it.hasNext() && removed < batchSize) {
            var entry = it.next();

            if (entry.getValue().isExpired(now) && records.remove(entry.getKey(), entry.getValue())) {
                removed++;
            }
        }

        return removed;
    }
}
