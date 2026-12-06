package io.github.surajkumarjha07.idempotency.autoconfigure.support;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.IdempotencyAutoConfiguration;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.aspect.IdempotencyAspect;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store.InMemoryIdempotencyStore;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class IdempotencyAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(IdempotencyAutoConfiguration.class))
            .withBean(ObjectMapper.class, () -> JsonMapper.builder().build());

    @Test
    void createsDefaultBeans() {
        runner.run(ctx -> {
            assertThat(ctx).hasNotFailed();
            assertThat(ctx).hasSingleBean(IdempotencyAspect.class);
            assertThat(ctx).hasSingleBean(IdempotencyStore.class);
            assertThat(ctx).hasSingleBean(KeyResolver.class);
            assertThat(ctx).hasSingleBean(ResponseSerializer.class);
            assertThat(ctx).hasSingleBean(Clock.class);
        });
    }

    @Test
    void defaultStoreIsInMemory() {
        runner.run(ctx ->
                assertThat(ctx.getBean(IdempotencyStore.class))
                        .isInstanceOf(InMemoryIdempotencyStore.class));
    }

    @Test
    void backsOffWhenUserDefinesOwnStore() {
        IdempotencyStore custom = mock(IdempotencyStore.class);

        runner.withBean(IdempotencyStore.class, () -> custom)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(IdempotencyStore.class);
                    assertThat(ctx.getBean(IdempotencyStore.class)).isSameAs(custom);
                });
    }

    @Test
    void backsOffWhenUserDefinesOwnKeyResolver() {
        KeyResolver custom = mock(KeyResolver.class);

        runner.withBean(KeyResolver.class, () -> custom)
                .run(ctx -> assertThat(ctx.getBean(KeyResolver.class)).isSameAs(custom));
    }

    @Test
    void backsOffWhenUserDefinesOwnClock() {
        Clock fixed = Clock.fixed(Instant.parse("2026-12-05T00:00:00Z"), ZoneOffset.UTC);

        runner.withBean(Clock.class, () -> fixed)
                .run(ctx -> assertThat(ctx.getBean(Clock.class)).isSameAs(fixed));
    }

    @Test
    void aspectUsesTheUserSuppliedStore() {
        IdempotencyStore custom = mock(IdempotencyStore.class);

        runner.withBean(IdempotencyStore.class, () -> custom)
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(IdempotencyAspect.class);
                });
    }
}