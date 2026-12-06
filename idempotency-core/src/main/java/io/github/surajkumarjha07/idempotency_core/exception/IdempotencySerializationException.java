package io.github.surajkumarjha07.idempotency_core.exception;

public class IdempotencySerializationException extends RuntimeException {
    public IdempotencySerializationException(String message) {
        super(message);
    }
    public IdempotencySerializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
