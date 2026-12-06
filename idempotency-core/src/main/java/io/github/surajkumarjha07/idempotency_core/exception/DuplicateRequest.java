package io.github.surajkumarjha07.idempotency_core.exception;

public class DuplicateRequest extends RuntimeException {
    public DuplicateRequest(String message) {
        super(message);
    }
}
