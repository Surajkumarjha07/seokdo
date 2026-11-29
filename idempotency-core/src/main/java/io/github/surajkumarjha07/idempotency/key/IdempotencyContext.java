package io.github.surajkumarjha07.idempotency.key;

import io.github.surajkumarjha07.idempotency.annotation.Idempotent;

import java.lang.reflect.Method;
import java.util.Map;

public record IdempotencyContext(
        Method method,
        Object[] args,
        Object target,
        Idempotent annotation,
        Map<String, String> headers
) {}