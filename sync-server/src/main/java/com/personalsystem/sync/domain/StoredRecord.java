package com.personalsystem.sync.domain;

/** A record as the server holds it, with its position in the log. */
public record StoredRecord(long seq, SyncRecord record) {
}