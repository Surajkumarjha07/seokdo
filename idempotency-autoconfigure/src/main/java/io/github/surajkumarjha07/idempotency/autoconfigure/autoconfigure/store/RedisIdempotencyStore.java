package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store;

import io.github.surajkumarjha07.idempotency_core.enums.IdempotencyStatus;
import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class RedisIdempotencyStore implements IdempotencyStore {
    private static final String PREFIX = "idempotency:";
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper mapper;
    private final Clock clock;

    public RedisIdempotencyStore(
            StringRedisTemplate redisTemplate,
            ObjectMapper mapper,
            Clock clock
    ) {
        this.redisTemplate = redisTemplate;
        this.mapper = mapper;
        this.clock = clock;
    }

//    Atomically release the lock, but only while the record is IN_PROGRESS (never delete a COMPLETED one)
    private static final DefaultRedisScript<Long> RELEASE_IF_IN_PROGRESS = new DefaultRedisScript<>(
            "local v = redis.call('GET', KEYS[1]) " +
                    "if v and string.find(v, '\"status\":\"IN_PROGRESS\"', 1, true) then " +
                    "return redis.call('DEL', KEYS[1]) end " +
                    "return 0",
            Long.class
    );

    @Override
    public boolean tryAcquire(String key, String requestHash, Duration lockTtl) {
        String prefixKey = PREFIX + key;

        IdempotencyRecord record = new IdempotencyRecord(
                key,
                IdempotencyStatus.IN_PROGRESS.name(),
                requestHash,
                null,
                clock.instant().plus(lockTtl)
        );

        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(prefixKey, toJson(record), lockTtl));
    }

    @Override
    public Optional<IdempotencyRecord> find(String key) {
        String prefixKey = PREFIX + key;
        String json = redisTemplate.opsForValue().get(prefixKey);

        return Optional.ofNullable(json).map(this::fromJson);
    }

    @Override
    public void complete(String key, byte[] response, Duration ttl) {
        find(key).ifPresent(existing -> {
            var done = new IdempotencyRecord(
                    key,
                    IdempotencyStatus.COMPLETED.name(),
                    existing.requestHash(),
                    response,
                    clock.instant().plus(ttl)
                    );

            String prefixKey = PREFIX + key;

            redisTemplate.opsForValue().setIfPresent(prefixKey, toJson(done), ttl);
        });
    }

    @Override
    public void release(String key) {
        redisTemplate.execute(RELEASE_IF_IN_PROGRESS, List.of(PREFIX + key));
    }

    private String toJson(IdempotencyRecord r) {
        return mapper.writeValueAsString(r);
    }
    private IdempotencyRecord fromJson(String s) {
        return mapper.readValue(s, IdempotencyRecord.class);
    }
}
