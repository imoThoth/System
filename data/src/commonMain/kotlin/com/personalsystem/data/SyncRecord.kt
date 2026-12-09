package com.personalsystem.data

import kotlinx.serialization.json.JsonObject

/**
 * One thing as the sync server stores it (see sync-contract/openapi.yaml).
 *
 * [payload] holds the thing's rows, table by table, for example
 * `{"item": [{"id": "…", "title": "Read"}], "step": [{…}, {…}]}`.
 * [schema] is the database version of the app that wrote it.
 */
data class SyncRecord(
    val type: String,
    val id: String,
    val schema: Int,
    val payload: JsonObject,
    val updatedAt: Long,
    val deviceId: String,
    val deleted: Boolean,
)