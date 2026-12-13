package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.aspect.IdempotencyAspect;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.key.DefaultKeyResolver;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.serialization.JacksonResponseSerializer;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.InMemoryIdempotencyStore;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.RedisIdempotencyStore;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;

@AutoConfiguration
public class IdempotencyAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    Clock idempotencyClock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    KeyResolver idempotencyKeyResolver() {
        return new DefaultKeyResolver();
    }

    @Bean
    @ConditionalOnMissingBean
    ResponseSerializer idempotencyResponseSerializer(ObjectMapper mapper) {
        return new JacksonResponseSerializer(mapper);
    }

    @Bean
    @ConditionalOnMissingBean(IdempotencyStore.class)
    @ConditionalOnProperty(name = "idempotency.store", havingValue = "in-memory", matchIfMissing = true)
    IdempotencyStore memoryStore(Clock clock) {
        return new InMemoryIdempotencyStore(clock);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(StringRedisTemplate.class)
    @ConditionalOnProperty(name = "idempotency.store", havingValue = "redis")
    static class RedisStoreConfiguration {
        @Bean
        @ConditionalOnMissingBean(IdempotencyStore.class)
        IdempotencyStore redisStore(
                StringRedisTemplate redisTemplate,
                ObjectMapper mapper,
                Clock clock
        ) {
            return new RedisIdempotencyStore(redisTemplate, mapper, clock);
        }
    }

    @Bean
    @ConditionalOnMissingBean
    IdempotencyAspect idempotencyAspect(IdempotencyStore store, KeyResolver resolver,
                                        ResponseSerializer serializer) {
        return new IdempotencyAspect(store, resolver, serializer, Duration.ofSeconds(60));
    }
}
