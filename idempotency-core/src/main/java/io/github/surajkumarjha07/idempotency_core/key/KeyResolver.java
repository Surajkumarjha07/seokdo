package io.github.surajkumarjha07.idempotency_core.key;

import io.github.surajkumarjha07.idempotency_core.contexts.IdempotencyContext;

public interface KeyResolver {
    String resolve(IdempotencyContext ctx);
}
