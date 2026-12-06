package io.github.surajkumarjha07.idempotency_core.exception;

public class RequestInProgressException extends RuntimeException {
    public RequestInProgressException(String message) {
        super(message);
    }
}
