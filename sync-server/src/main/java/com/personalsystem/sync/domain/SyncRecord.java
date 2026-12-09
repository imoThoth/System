package com.personalsystem.sync.domain;

/** One record from a device. payloadJson is the feature's data as JSON text; the server never reads inside it. */
public record SyncRecord(
        String type,
        String id,
        int schema,
        String payloadJson,
        long updatedAt,
        String deviceId,
        boolean deleted) {
}