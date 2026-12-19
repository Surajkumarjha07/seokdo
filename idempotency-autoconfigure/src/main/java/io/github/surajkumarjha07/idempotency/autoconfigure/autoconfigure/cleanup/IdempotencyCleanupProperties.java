package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.cleanup;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "idempotency.cleanup")
public class IdempotencyCleanupProperties {
    private boolean enabled = false;
    private Duration interval = Duration.ofMinutes(10);
    private int batchSize = 500;

    public Duration getInterval() {
        return interval;
    }

    public void setInterval(Duration interval) {
        this.interval = interval;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
