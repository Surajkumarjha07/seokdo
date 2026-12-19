package io.github.surajkumarjha07.idempotency.autoconfigure.store;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.RedisIdempotencyStore;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class RedisIdempotencyStoreCleanupTest {

    @Test
    void deleteExpiredIsANoOpBecauseRedisExpiresKeysNatively() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        var store = new RedisIdempotencyStore(template, JsonMapper.builder().build(), Clock.systemUTC());

        assertThat(store.deleteExpired(500)).isZero();
        verifyNoInteractions(template);
    }
}
