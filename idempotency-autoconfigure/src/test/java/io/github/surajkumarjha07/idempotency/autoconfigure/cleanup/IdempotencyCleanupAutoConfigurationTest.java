package io.github.surajkumarjha07.idempotency.autoconfigure.cleanup;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.IdempotencyAutoConfiguration;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupProperties;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupTask;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class IdempotencyCleanupAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(IdempotencyAutoConfiguration.class))
            .withBean(ObjectMapper.class, () -> JsonMapper.builder().build());

    @Test
    void cleanupTaskIsAbsentByDefault() {
        runner.run(ctx -> {
            assertThat(ctx).hasNotFailed();
            assertThat(ctx).doesNotHaveBean(IdempotencyCleanupTask.class);
        });
    }

    @Test
    void cleanupTaskIsAbsentWhenExplicitlyDisabled() {
        runner.withPropertyValues("idempotency.cleanup.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(IdempotencyCleanupTask.class));
    }

    @Test
    void cleanupTaskIsCreatedAndStartedForInMemoryWhenEnabled() {
        runner.withPropertyValues("idempotency.cleanup.enabled=true")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(IdempotencyCleanupTask.class);
                    assertThat(ctx.getBean(IdempotencyCleanupTask.class).isRunning()).isTrue();
                });
    }

    @Test
    void cleanupTaskIsSkippedForRedis() {
        runner.withPropertyValues("idempotency.store=redis", "idempotency.cleanup.enabled=true")
                .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).doesNotHaveBean(IdempotencyCleanupTask.class);
                });
    }

    @Test
    void cleanupPropertiesBindFromConfiguration() {
        runner.withPropertyValues(
                        "idempotency.cleanup.enabled=true",
                        "idempotency.cleanup.interval=1m",
                        "idempotency.cleanup.batch-size=50")
                .run(ctx -> {
                    var props = ctx.getBean(IdempotencyCleanupProperties.class);
                    assertThat(props.isEnabled()).isTrue();
                    assertThat(props.getInterval()).isEqualTo(Duration.ofMinutes(1));
                    assertThat(props.getBatchSize()).isEqualTo(50);
                });
    }

    @Test
    void cleanupTaskWorksWithUserSuppliedStore() {
        var custom = mock(io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore.class);

        runner.withPropertyValues("idempotency.cleanup.enabled=true")
                .withBean(io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore.class, () -> custom)
                .run(ctx -> assertThat(ctx).hasSingleBean(IdempotencyCleanupTask.class));
    }
}