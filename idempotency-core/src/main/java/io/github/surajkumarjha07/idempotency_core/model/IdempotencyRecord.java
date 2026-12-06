package io.github.surajkumarjha07.idempotency_core.model;

import java.time.Instant;

public record IdempotencyRecord(
        String key,
        String status,
        String requestHash,
        byte[] response,
        Instant expiresAt
) {
    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
