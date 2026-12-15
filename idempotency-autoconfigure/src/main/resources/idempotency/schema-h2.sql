CREATE TABLE IF NOT EXISTS idempotency_record (
    idem_key     CHAR(64)     NOT NULL PRIMARY KEY,
    status       VARCHAR(20)  NOT NULL,
    request_hash CHAR(64)     NOT NULL,
    response     BLOB,
    expires_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_idempotency_expires ON idempotency_record (expires_at);
