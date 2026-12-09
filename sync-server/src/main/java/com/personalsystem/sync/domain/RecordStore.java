package com.personalsystem.sync.domain;

import java.util.List;

/** Port: where records are kept. Postgres in production; any store that keeps the latest version per (type, id). */
public interface RecordStore {
    /** Keeps each record only if it is newer than the one held for its (type, id). */
    PushResult store(List<SyncRecord> records);

    /** Records stored after since, oldest first, at most limit of them. */
    Page after(long since, int limit);
}