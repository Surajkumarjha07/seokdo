package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.store;

import io.github.surajkumarjha07.idempotency_core.enums.IdempotencyStatus;
import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

public class JdbcIdempotencyStore implements IdempotencyStore {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final String table;

    // SQL built once from the table name
    private final String insertSql;
    private final String selectSql;
    private final String completeSql;
    private final String releaseSql;
    private final String deleteExpiredSql;

    private static final RowMapper<IdempotencyRecord> ROW_MAPPER = (rs, i) -> new IdempotencyRecord(
            rs.getString("idem_key"),
            rs.getString("status"),
            rs.getString("request_hash"),
            rs.getBytes("response"),
            rs.getTimestamp("expires_at").toInstant());

    public JdbcIdempotencyStore(JdbcTemplate jdbc, Clock clock, String tableName) {
        if (!tableName.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid table name: " + tableName);
        }

        this.jdbc = jdbc;
        this.clock = clock;
        this.table = tableName;

        this.insertSql = "INSERT INTO " + table
                + " (idem_key, status, request_hash, response, expires_at) VALUES (?, ?, ?, NULL, ?)";
        this.selectSql = "SELECT * FROM " + table
                + " WHERE idem_key = ? AND expires_at > ?";
        this.completeSql = "UPDATE " + table
                + " SET status = ?, response = ?, expires_at = ? WHERE idem_key = ?";
        this.releaseSql = "DELETE FROM " + table + " WHERE idem_key = ? AND status = ?";
        this.deleteExpiredSql = "DELETE FROM " + table + " WHERE idem_key =? AND expires_at <= ?";
    }

    @Override
    public boolean tryAcquire(String key, String requestHash, Duration lockTtl) {
        String hashedKey = hashKey(key);
        Instant now = clock.instant();
        Instant expiresAt = now.plus(lockTtl);

        jdbc.update(deleteExpiredSql, hashedKey, Timestamp.from(now));

        try {
            jdbc.update(insertSql, hashedKey, IdempotencyStatus.IN_PROGRESS.name(),
                    requestHash, Timestamp.from(expiresAt));
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public Optional<IdempotencyRecord> find(String key) {
        return jdbc.query(selectSql, ROW_MAPPER, hashKey(key), Timestamp.from(clock.instant()))
                .stream().findFirst();
    }

    @Override
    public void complete(String key, byte[] response, Duration ttl) {
        String hashedKey = hashKey(key);
        Instant expiresAt = clock.instant().plus(ttl);

        jdbc.update(
                completeSql,
                IdempotencyStatus.COMPLETED.name(),
                response,
                Timestamp.from(expiresAt),
                hashedKey
        );
    }

    @Override
    public void release(String key) {
        jdbc.update(
                releaseSql,
                hashKey(key),
                IdempotencyStatus.IN_PROGRESS.name()
        );
    }

    @Override
    public int deleteExpired(int batchSize) {
        Timestamp now = Timestamp.from(clock.instant());

        List<String> keys = jdbc.query(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT idem_key FROM " + table + " WHERE expires_at <= ?"
            );
            ps.setTimestamp(1, now);
            ps.setMaxRows(batchSize);
            return ps;
        }, (rs, i) -> rs.getString(1));

        if (keys.isEmpty()) return 0;

        jdbc.batchUpdate(
                "DELETE FROM " + table + " WHERE idem_key = ? AND expires_at <= ?",
                keys,
                keys.size(),
                (ps, key) -> {
                    ps.setString(1, key);
                    ps.setTimestamp(2, now);
                });

        return keys.size();
    }

    private static String hashKey(String key) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
