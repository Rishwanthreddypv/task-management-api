// DAY 2 - Mini Project 3 - System Design
// Purpose: Atomically reserve per-user keys and store successful task responses in PostgreSQL.
package com.growfin.task_management_api.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public class IdempotencyRepository {
    private final JdbcTemplate jdbc;

    public IdempotencyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // PostgreSQL serializes concurrent reservations on the unique key.
    // An expired key can be replaced atomically in the same statement.
    public boolean reserve(long userId, UUID key, String fingerprint) {
        return jdbc.update("""
                INSERT INTO idempotency_keys (user_id, idempotency_key, fingerprint, expires_at)
                VALUES (?, ?, ?, clock_timestamp() + interval '24 hours')
                ON CONFLICT (user_id, idempotency_key) DO UPDATE
                SET fingerprint = EXCLUDED.fingerprint, response_json = NULL,
                    expires_at = clock_timestamp() + interval '24 hours'
                WHERE idempotency_keys.expires_at <= clock_timestamp()
                """, userId, key, fingerprint) == 1;
    }

    public StoredResult find(long userId, UUID key) {
        return jdbc.queryForObject("""
                SELECT fingerprint, response_json FROM idempotency_keys
                WHERE user_id = ? AND idempotency_key = ?
                """, (rs, row) -> new StoredResult(rs.getString("fingerprint"),
                rs.getString("response_json")), userId, key);
    }

    public void saveResult(long userId, UUID key, String responseJson) {
        jdbc.update("""
                UPDATE idempotency_keys SET response_json = CAST(? AS jsonb),
                    expires_at = clock_timestamp() + interval '24 hours'
                WHERE user_id = ? AND idempotency_key = ?
                """, responseJson, userId, key);
    }

    public record StoredResult(String fingerprint, String responseJson) {
    }
}
