package io.github.surajkumarjha07.idempotency_core.exception;

public class BadRequest extends RuntimeException {
    public BadRequest(String message) {
        super(message);
    }
}
