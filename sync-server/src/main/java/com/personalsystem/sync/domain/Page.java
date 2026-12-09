package com.personalsystem.sync.domain;

import java.util.List;

/** A page of records after a cursor. more: ask again with cursor. */
public record Page(List<StoredRecord> records, long cursor, boolean more) {
}