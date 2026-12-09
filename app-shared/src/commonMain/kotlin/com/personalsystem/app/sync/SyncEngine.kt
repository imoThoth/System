package com.personalsystem.app.sync

import com.personalsystem.data.SyncCodec
import com.personalsystem.data.SyncRecord
import com.personalsystem.data.SyncedDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/** What one sync did. */
data class SyncReport(val pushed: Int, val pulled: Int, val applied: Int)

/**
 * One sync: push everything marked as changed, then pull everything after the cursor and apply it.
 *
 * Push comes first. If both devices edited the same thing, the server keeps the most recent edit
 * whichever arrives first, and the pull then brings the winner back here.
 *
 * [dbContext] is where database work runs (Dispatchers.IO in the app); tests leave it empty.
 */
class SyncEngine(
    private val database: SyncedDatabase,
    private val api: SyncApi,
    private val clock: () -> Long,
    private val dbContext: CoroutineContext = EmptyCoroutineContext,
    private val pushBatch: Int = 200,
    private val pullLimit: Int = 500,
) {
    private val codec = SyncCodec(database)
    private val state = database.syncQueries
    private val running = Mutex()

    val deviceId: String get() = state.stateValue("deviceId").executeAsOne()

    /** When the last sync finished (epoch millis), or null if it never has. */
    fun lastSyncedAt(): Long? = state.stateValue(LAST_SYNCED).executeAsOneOrNull()?.toLongOrNull()

    /** Runs one sync. If one is already running, waits for it and then runs again. */
    suspend fun sync(): SyncReport = running.withLock {
        val pushed = push()
        val (pulled, applied) = pull()
        db { state.setState(LAST_SYNCED, clock().toString()) }
        SyncReport(pushed, pulled, applied)
    }

    private suspend fun <T> db(block: () -> T): T = withContext(dbContext) { block() }

    private suspend fun push(): Int {
        val me = db { deviceId }
        var pushed = 0
        // Bounded, so a device being edited non-stop can't keep sync going forever.
        repeat(MAX_ROUNDS) {
            val dirty = db { state.dirty(pushBatch.toLong()).executeAsList() }
            if (dirty.isEmpty()) return pushed
            val records = db { dirty.mapNotNull { codec.export(it.type, it.id) } }
            if (records.isNotEmpty()) api.push(me, records)
            // Only clears what was sent: an edit made meanwhile has a newer updated_at and stays dirty.
            db { database.transaction { dirty.forEach { state.markClean(it.type, it.id, it.updated_at) } } }
            pushed += records.size
        }
        return pushed
    }

    /** Pulls every page first, then applies them together, so a check-in and its habit land as one. */
    private suspend fun pull(): Pair<Int, Int> {
        val me = db { deviceId }
        var cursor = db { state.stateValue(CURSOR).executeAsOneOrNull()?.toLongOrNull() ?: 0L }
        val pulled = mutableListOf<SyncRecord>()
        do {
            val page = api.pull(cursor, pullLimit)
            pulled += page.records
            cursor = page.cursor
        } while (page.more)

        val applied = db {
            // Our own pushes come back too; skip the ones we already have exactly.
            val fresh = pulled.filterNot { r ->
                r.deviceId == me && state.entity(r.type, r.id).executeAsOneOrNull()?.updated_at == r.updatedAt
            }
            val count = codec.apply(fresh)
            state.setState(CURSOR, cursor.toString())
            count
        }
        return pulled.size to applied
    }

    private companion object {
        const val CURSOR = "cursor"
        const val LAST_SYNCED = "lastSyncedAt"
        const val MAX_ROUNDS = 50
    }
}