package com.personalsystem.sync.domain;

/**
 * One synced thing as the server stores it. The payload is kept as JSON text and never
 * looked inside, so the app can change what it puts there without a server change.
 */
public record SyncRecord(
        String type,
        String id,
        int schema,
        String payloadJson,
        long updatedAt,
        String deviceId,
        boolean deleted) {
}