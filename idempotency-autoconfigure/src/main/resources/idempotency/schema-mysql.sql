CREATE TABLE IF NOT EXISTS idempotency_record (
    idem_key CHAR(64) NOT NULL PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    response LONGBLOB,
    expires_at TIMESTAMP(6) NOT NULL,
    INDEX idx_idempotency_expires (expires_at)
);
