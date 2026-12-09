package com.personalsystem.sync.web;

import java.util.List;
import tools.jackson.databind.JsonNode;

/** The JSON shapes from sync-contract/openapi.yaml. payload stays a JSON tree, so unknown fields are kept. */
final class SyncDtos {
    private SyncDtos() {}

    record RecordDto(String type, String id, int schema, JsonNode payload, long updatedAt, String deviceId, boolean deleted) {}

    record StoredRecordDto(long seq, String type, String id, int schema, JsonNode payload, long updatedAt, String deviceId, boolean deleted) {}

    record PushRequest(String deviceId, List<RecordDto> records) {}

    record PushResponse(int stored, int ignored, long cursor) {}

    record PullResponse(List<StoredRecordDto> records, long cursor, boolean more) {}
}