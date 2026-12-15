CREATE TABLE IF NOT EXISTS idempotency_record (
    idem_key CHAR(64) NOT NULL PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    response BYTEA,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_idempotency_expires ON idempotency_record (expires_at);
