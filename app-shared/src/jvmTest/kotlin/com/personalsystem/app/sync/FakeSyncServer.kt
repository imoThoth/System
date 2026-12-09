package com.personalsystem.app.sync

import com.personalsystem.data.SyncRecord
import kotlinx.serialization.json.Json

/**
 * An in-memory stand-in for sync-server with the same rules: one copy per (type, id), the most
 * recent edit (updatedAt, then deviceId) wins, and every stored record gets the next seq.
 * Records go through SyncWire both ways, as they would over HTTP.
 */
class FakeSyncServer : SyncApi {
    private class Stored(val seq: Long, val record: SyncRecord)

    private val records = mutableMapOf<Pair<String, String>, Stored>()
    private var seq = 0L
    var pushes = 0
        private set

    val count: Int get() = records.size

    private fun overWire(r: SyncRecord) =
        SyncWire.record(Json.parseToJsonElement(SyncWire.record(r).toString()) as kotlinx.serialization.json.JsonObject)

    private fun newer(a: SyncRecord, b: SyncRecord) =
        a.updatedAt > b.updatedAt || (a.updatedAt == b.updatedAt && a.deviceId > b.deviceId)

    override suspend fun push(deviceId: String, records: List<SyncRecord>): PushResult {
        pushes++
        var stored = 0
        var ignored = 0
        for (r in records.map(::overWire)) {
            val key = r.type to r.id
            val existing = this.records[key]
            if (existing == null || newer(r, existing.record)) {
                this.records[key] = Stored(++seq, r)
                stored++
            } else {
                ignored++
            }
        }
        return PushResult(stored, ignored, seq)
    }

    override suspend fun pull(since: Long, limit: Int): PullPage {
        val after = records.values.filter { it.seq > since }.sortedBy { it.seq }
        val page = after.take(limit)
        return PullPage(
            records = page.map { overWire(it.record) },
            cursor = page.lastOrNull()?.seq ?: since,
            more = after.size > limit,
        )
    }
}