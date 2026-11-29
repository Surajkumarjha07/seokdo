package io.github.surajkumarjha07.idempotency.exception;

public class PayloadMismatchException extends RuntimeException {
    public PayloadMismatchException(String message) {
        super(message);
    }
}
