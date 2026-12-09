package com.personalsystem.sync.adapter;

import com.personalsystem.sync.domain.Page;
import com.personalsystem.sync.domain.PushResult;
import com.personalsystem.sync.domain.RecordStore;
import com.personalsystem.sync.domain.StoredRecord;
import com.personalsystem.sync.domain.SyncRecord;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: the record store in Postgres, in plain SQL. */
@Repository
class JdbcRecordStore implements RecordStore {
    /** Any fixed number: pushes take this lock so they run one at a time and seq is always committed in order. */
    private static final long PUSH_LOCK = 4_242L;

    private final JdbcClient jdbc;

    JdbcRecordStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public PushResult store(List<SyncRecord> records) {
        jdbc.sql("SELECT pg_advisory_xact_lock(:lock)").param("lock", PUSH_LOCK).query().singleRow();
        int stored = 0;
        for (SyncRecord r : records) {
            stored += jdbc.sql("""
                    INSERT INTO sync_record (type, id, schema_version, payload, updated_at, device_id, deleted)
                    VALUES (:type, :id, :schema, CAST(:payload AS jsonb), :updatedAt, :deviceId, :deleted)
                    ON CONFLICT (type, id) DO UPDATE SET
                        seq            = nextval('sync_record_seq_seq'),
                        schema_version = EXCLUDED.schema_version,
                        payload        = EXCLUDED.payload,
                        updated_at     = EXCLUDED.updated_at,
                        device_id      = EXCLUDED.device_id,
                        deleted        = EXCLUDED.deleted
                    WHERE (EXCLUDED.updated_at, EXCLUDED.device_id) > (sync_record.updated_at, sync_record.device_id)
                    """)
                    .param("type", r.type())
                    .param("id", r.id())
                    .param("schema", r.schema())
                    .param("payload", r.payloadJson())
                    .param("updatedAt", r.updatedAt())
                    .param("deviceId", r.deviceId())
                    .param("deleted", r.deleted())
                    .update();
        }
        long cursor = jdbc.sql("SELECT COALESCE(MAX(seq), 0) FROM sync_record").query(Long.class).single();
        return new PushResult(stored, records.size() - stored, cursor);
    }

    @Override
    @Transactional(readOnly = true)
    public Page after(long since, int limit) {
        List<StoredRecord> rows = jdbc.sql("""
                SELECT seq, type, id, schema_version, payload::text AS payload, updated_at, device_id, deleted
                FROM sync_record
                WHERE seq > :since
                ORDER BY seq
                LIMIT :limit
                """)
                .param("since", since)
                .param("limit", limit + 1)
                .query((rs, n) -> new StoredRecord(
                        rs.getLong("seq"),
                        new SyncRecord(
                                rs.getString("type"),
                                rs.getString("id"),
                                rs.getInt("schema_version"),
                                rs.getString("payload"),
                                rs.getLong("updated_at"),
                                rs.getString("device_id"),
                                rs.getBoolean("deleted"))))
                .list();
        boolean more = rows.size() > limit;
        List<StoredRecord> page = more ? rows.subList(0, limit) : rows;
        long cursor = page.isEmpty() ? since : page.get(page.size() - 1).seq();
        return new Page(List.copyOf(page), cursor, more);
    }
}