package io.github.surajkumarjha07.idempotency.key;

public interface KeyResolver {
    String resolve(IdempotencyContext ctx);
}
