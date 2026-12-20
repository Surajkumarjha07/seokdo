package io.github.surajkumarjha07.idempotency.autoconfigure.cleanup;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupProperties;
import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup.IdempotencyCleanupTask;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class IdempotencyCleanupTaskTest {

    private final IdempotencyStore store = mock(IdempotencyStore.class);
    private final IdempotencyCleanupProperties props = new IdempotencyCleanupProperties();
    private IdempotencyCleanupTask task;

    private IdempotencyCleanupTask newTask(int batchSize) {
        props.setEnabled(true);
        props.setInterval(Duration.ofMillis(50));
        props.setBatchSize(batchSize);
        task = new IdempotencyCleanupTask(store, props);
        return task;
    }

    @AfterEach
    void tearDown() {
        if (task != null) task.stop();
    }

    @Test
    void propertiesHaveSafeDefaults() {
        var defaults = new IdempotencyCleanupProperties();

        assertThat(defaults.isEnabled()).isFalse();
        assertThat(defaults.getInterval()).isEqualTo(Duration.ofMinutes(10));
        assertThat(defaults.getBatchSize()).isEqualTo(500);
    }

    @Test
    void startAndStopControlRunningState() {
        newTask(10);
        assertThat(task.isRunning()).isFalse();

        task.start();
        assertThat(task.isRunning()).isTrue();

        task.stop();
        assertThat(task.isRunning()).isFalse();
    }

    @Test
    void startTwiceDoesNotCreateASecondExecutor() {
        newTask(10);
        task.start();
        task.start();

        assertThat(task.isRunning()).isTrue();
    }

    @Test
    void sweepCallsDeleteExpiredWithConfiguredBatchSize() {
        newTask(10);
        task.start();

        verify(store, timeout(2000).atLeastOnce()).deleteExpired(10);
    }

    @Test
    void sweepKeepsLoopingWhileBatchesAreFull() {
        when(store.deleteExpired(2)).thenReturn(2, 2, 1, 0);
        newTask(2);
        task.start();

        // 2 (full) -> 2 (full) -> 1 (partial, stop). Later ticks call again, hence atLeast.
        verify(store, timeout(2000).atLeast(3)).deleteExpired(2);
    }

    @Test
    void failureInOneSweepDoesNotKillTheSchedule() {
        when(store.deleteExpired(10)).thenThrow(new RuntimeException("db down")).thenReturn(0);
        newTask(10);
        task.start();

        verify(store, timeout(2000).atLeast(2)).deleteExpired(10);
        assertThat(task.isRunning()).isTrue();
    }

    @Test
    void noSweepRunsAfterStop() throws Exception {
        newTask(10);
        task.start();
        verify(store, timeout(2000).atLeastOnce()).deleteExpired(10);

        task.stop();
        clearInvocations(store);
        Thread.sleep(200);

        verifyNoInteractions(store);
    }
}