package com.personalsystem.sync.domain;

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/** The contract's rules, checked before anything is stored. */
@Service
public class SyncService {
    public static final int MAX_RECORDS = 500;
    private static final Pattern TYPE = Pattern.compile("^[a-z][a-z0-9.]*$");

    private final RecordStore store;

    public SyncService(RecordStore store) {
        this.store = store;
    }

    public PushResult push(String deviceId, List<SyncRecord> records) {
        require(deviceId != null && !deviceId.isBlank() && deviceId.length() <= 64, "deviceId must be 1 to 64 characters.");
        require(records != null, "records is required.");
        require(records.size() <= MAX_RECORDS, "At most " + MAX_RECORDS + " records per push.");
        for (int i = 0; i < records.size(); i++) {
            SyncRecord r = records.get(i);
            String at = "records[" + i + "]: ";
            require(r.type() != null && r.type().length() <= 64 && TYPE.matcher(r.type()).matches(), at + "type must be lower case, like quest or xp.event.");
            require(r.id() != null && !r.id().isEmpty() && r.id().length() <= 200, at + "id must be 1 to 200 characters.");
            require(r.schema() >= 1, at + "schema must be 1 or more.");
            require(r.payloadJson() != null, at + "payload must be a JSON object.");
            require(r.deviceId() != null && !r.deviceId().isBlank() && r.deviceId().length() <= 64, at + "deviceId must be 1 to 64 characters.");
        }
        return store.store(records);
    }

    public Page pull(long since, int limit) {
        require(since >= 0, "since must be 0 or more.");
        require(limit >= 1 && limit <= MAX_RECORDS, "limit must be 1 to " + MAX_RECORDS + ".");
        return store.after(since, limit);
    }

    private static void require(boolean ok, String detail) {
        if (!ok) throw new InvalidRequest(detail);
    }
}