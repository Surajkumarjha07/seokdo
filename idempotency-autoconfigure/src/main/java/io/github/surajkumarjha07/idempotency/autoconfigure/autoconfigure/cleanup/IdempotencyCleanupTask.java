package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup;

import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IdempotencyCleanupTask implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(IdempotencyCleanupTask.class);

    private final IdempotencyStore store;
    private final IdempotencyCleanupProperties props;
    private ScheduledExecutorService executor;

    public IdempotencyCleanupTask(IdempotencyStore store, IdempotencyCleanupProperties props) {
        this.store = store;
        this.props = props;
    }

    @Override
    public synchronized void start() {
        if (executor != null) return;

        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "idempotency-cleanup");
            t.setDaemon(true);
            return t;
        });

        long ms = props.getInterval().toMillis();
        log.info("Idempotency cleanup scheduled every {} ms, batch size {}", ms, props.getBatchSize());
        executor.scheduleWithFixedDelay(this::sweep, ms, ms, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    @Override
    public synchronized boolean isRunning() {
        return executor != null;
    }

    private void sweep() {
        try {
            int total = 0, deleted;

            do {
                deleted = store.deleteExpired(props.getBatchSize());
                total += deleted;
            } while (deleted == props.getBatchSize());

            if (total > 0) log.info("Idempotency cleanup removed {} expired rows", total);
        } catch (Exception e) {
            log.error("Idempotency cleanup failed", e);
        }
    }
}
