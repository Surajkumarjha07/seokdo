package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.aspect.IdempotencyAspect;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.key.DefaultKeyResolver;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.serialization.JacksonResponseSerializer;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.InMemoryIdempotencyStore;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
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
    IdempotencyStore memoryStore(Clock clock) {
        return new InMemoryIdempotencyStore(clock);
    }

    @Bean
    @ConditionalOnMissingBean
    IdempotencyAspect idempotencyAspect(IdempotencyStore store, KeyResolver resolver,
                                        ResponseSerializer serializer) {
        return new IdempotencyAspect(store, resolver, serializer, Duration.ofSeconds(60));
    }
}
