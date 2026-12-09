package com.personalsystem.app.sync

import com.personalsystem.data.SyncRecord
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.Json

/** What the server said after a push. */
data class PushResult(val stored: Int, val ignored: Int, val cursor: Long)

/** One page of a pull: the records after the cursor, the new cursor, and whether more are waiting. */
data class PullPage(val records: List<SyncRecord>, val cursor: Long, val more: Boolean)

/** The server answered with an error (an RFC 9457 problem). */
class SyncException(val status: Int, val title: String, val detail: String?) :
    Exception("$status $title" + (detail?.let { ": $it" } ?: ""))

/**
 * The JSON of sync-contract/openapi.yaml, by hand: the field names live here and nowhere else.
 * Fields this version doesn't know are ignored; payloads pass through untouched.
 */
object SyncWire {
    fun record(r: SyncRecord): JsonObject = buildJsonObject {
        put("type", r.type)
        put("id", r.id)
        put("schema", r.schema)
        put("payload", r.payload)
        put("updatedAt", r.updatedAt)
        put("deviceId", r.deviceId)
        put("deleted", r.deleted)
    }

    fun record(json: JsonObject): SyncRecord = SyncRecord(
        type = json.getValue("type").jsonPrimitive.content,
        id = json.getValue("id").jsonPrimitive.content,
        schema = json.getValue("schema").jsonPrimitive.int,
        payload = json["payload"] as? JsonObject ?: JsonObject(emptyMap()),
        updatedAt = json.getValue("updatedAt").jsonPrimitive.long,
        deviceId = json.getValue("deviceId").jsonPrimitive.content,
        deleted = json["deleted"]?.jsonPrimitive?.boolean ?: false,
    )

    fun pushRequest(deviceId: String, records: List<SyncRecord>): String = buildJsonObject {
        put("deviceId", deviceId)
        put("records", JsonArray(records.map(::record)))
    }.toString()

    fun pushResult(text: String): PushResult {
        val json = Json.parseToJsonElement(text).jsonObject
        return PushResult(
            stored = json.getValue("stored").jsonPrimitive.int,
            ignored = json.getValue("ignored").jsonPrimitive.int,
            cursor = json.getValue("cursor").jsonPrimitive.long,
        )
    }

    fun pullPage(text: String): PullPage {
        val json = Json.parseToJsonElement(text).jsonObject
        return PullPage(
            records = json.getValue("records").jsonArray.map { record(it.jsonObject) },
            cursor = json.getValue("cursor").jsonPrimitive.long,
            more = json["more"]?.jsonPrimitive?.boolean ?: false,
        )
    }

    /** Reads a problem body; falls back to the bare status if the body isn't one. */
    fun problem(status: Int, text: String): SyncException {
        val json = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
        return SyncException(
            status = status,
            title = json?.get("title")?.jsonPrimitive?.content ?: "HTTP $status",
            detail = json?.get("detail")?.jsonPrimitive?.content,
        )
    }
}