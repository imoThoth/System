package com.personalsystem.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlPreparedStatement
import com.personalsystem.data.db.SystemDatabase
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Turns things in the database into sync records and back, for every table in [SyncTriggers].
 *
 * It is generic on purpose: it reads each table's columns from the database itself, so adding
 * a column or a table needs no change here.
 * - Columns this version doesn't have are ignored when applying, and columns missing from a
 *   record get their default.
 * - Records of types this version doesn't know are skipped, and stay on the server.
 */
class SyncCodec(private val database: SyncedDatabase) {
    private val driver = database.driver
    private val sync = database.syncQueries
    private val schema = SystemDatabase.Schema.version.toInt()

    private class Column(val name: String, val integer: Boolean)

    private val columnCache = mutableMapOf<String, List<Column>>()

    /** Every type this version of the app syncs. */
    val types: Set<String> = SyncTriggers.watched.mapTo(linkedSetOf()) { it.type }

    private fun tablesOf(type: String) = SyncTriggers.watched.filter { it.type == type }

    /** The thing as it is now, or null if it was never marked for sync. A missing main row means deleted. */
    fun export(type: String, id: String): SyncRecord? {
        val entity = sync.entity(type, id).executeAsOneOrNull() ?: return null
        val tables = tablesOf(type)
        if (tables.isEmpty()) return null
        val rows = tables.associate { it.table to rowsOf(it, id) }
        val deleted = rows.getValue(tables.first().table).isEmpty()
        return SyncRecord(
            type = type,
            id = id,
            schema = schema,
            payload = if (deleted) JsonObject(emptyMap()) else JsonObject(rows.mapValues { JsonArray(it.value) }),
            updatedAt = entity.updated_at,
            deviceId = entity.device_id,
            deleted = deleted,
        )
    }

    /**
     * Writes pulled records into the database without marking them for pushing back.
     * Where this device has a newer unpushed edit of the same thing, the local edit wins.
     * Returns how many records were written.
     */
    fun apply(records: List<SyncRecord>): Int {
        var written = 0
        database.transaction {
            // A check-in may arrive before its habit; references are checked at the end instead.
            driver.execute(null, "PRAGMA defer_foreign_keys = ON", 0)
            sync.startApplying()
            for (record in records) {
                val tables = tablesOf(record.type)
                if (tables.isEmpty() || localWins(record)) continue
                write(record, tables)
                sync.recordPulled(record.type, record.id, record.updatedAt, record.deviceId)
                written++
            }
            dropOrphans()
            sync.stopApplying()
        }
        return written
    }

    /** Most recent edit wins, the same order the server uses: updatedAt, then deviceId. */
    private fun localWins(record: SyncRecord): Boolean {
        val local = sync.entity(record.type, record.id).executeAsOneOrNull() ?: return false
        if (local.dirty == 0L) return false
        return local.updated_at > record.updatedAt ||
                (local.updated_at == record.updatedAt && local.device_id > record.deviceId)
    }

    private fun write(record: SyncRecord, tables: List<SyncTriggers.Watch>) {
        val main = tables.first()
        val parts = tables.drop(1)
        if (record.deleted) {
            (parts.asReversed() + main).forEach { delete(it, record.id) }
            return
        }
        // The main row is updated in place, never deleted: deleting a habit would also
        // delete its check-ins, which are synced separately.
        val mainRow = (record.payload[main.table] as? JsonArray)?.firstOrNull() as? JsonObject
        if (mainRow != null) upsert(main, mainRow, record.id)
        for (part in parts) {
            delete(part, record.id)
            val rows = record.payload[part.table] as? JsonArray ?: continue
            rows.forEach { (it as? JsonObject)?.let { row -> insert(part.table, row) } }
        }
    }

    private fun columns(table: String): List<Column> = columnCache.getOrPut(table) {
        driver.executeQuery(null, "PRAGMA table_info(\"$table\")", { c ->
            val list = mutableListOf<Column>()
            while (c.next().value) {
                list += Column(c.getString(1)!!, c.getString(2).orEmpty().uppercase().contains("INT"))
            }
            QueryResult.Value(list)
        }, 0).value
    }

    private fun rowsOf(watch: SyncTriggers.Watch, id: String): List<JsonObject> {
        val cols = columns(watch.table)
        val sql = "SELECT ${cols.joinToString { "\"${it.name}\"" }} FROM \"${watch.table}\" " +
                "WHERE ${watch.key()} = ? ORDER BY rowid"
        return driver.executeQuery(null, sql, { c ->
            val list = mutableListOf<JsonObject>()
            while (c.next().value) {
                list += buildJsonObject {
                    cols.forEachIndexed { i, col ->
                        val value = if (col.integer) c.getLong(i)?.let(::JsonPrimitive) else c.getString(i)?.let(::JsonPrimitive)
                        put(col.name, value ?: JsonNull)
                    }
                }
            }
            QueryResult.Value(list)
        }, 1) { bindString(0, id) }.value
    }

    private fun delete(watch: SyncTriggers.Watch, id: String) {
        driver.execute(null, "DELETE FROM \"${watch.table}\" WHERE ${watch.key()} = ?", 1) { bindString(0, id) }
    }

    /** The columns both this database and the row have. */
    private fun shared(table: String, row: JsonObject) = columns(table).filter { it.name in row }

    private fun insert(table: String, row: JsonObject, orIgnore: Boolean = false) {
        val cols = shared(table, row)
        if (cols.isEmpty()) return
        val verb = if (orIgnore) "INSERT OR IGNORE" else "INSERT OR REPLACE"
        val sql = "$verb INTO \"$table\" (${cols.joinToString { "\"${it.name}\"" }}) " +
                "VALUES (${cols.joinToString { "?" }})"
        driver.execute(null, sql, cols.size) { cols.forEachIndexed { i, col -> bind(i, col, row[col.name]) } }
    }

    /** Insert if new, otherwise update in place (works on Android 8's SQLite, which has no UPSERT). */
    private fun upsert(watch: SyncTriggers.Watch, row: JsonObject, id: String) {
        insert(watch.table, row, orIgnore = true)
        val cols = shared(watch.table, row)
        if (cols.isEmpty()) return
        val sql = "UPDATE \"${watch.table}\" SET ${cols.joinToString { "\"${it.name}\" = ?" }} WHERE ${watch.key()} = ?"
        driver.execute(null, sql, cols.size + 1) {
            cols.forEachIndexed { i, col -> bind(i, col, row[col.name]) }
            bindString(cols.size, id)
        }
    }

    private fun SqlPreparedStatement.bind(index: Int, col: Column, value: JsonElement?) {
        val p = value as? JsonPrimitive
        when {
            p == null || p is JsonNull -> if (col.integer) bindLong(index, null) else bindString(index, null)
            col.integer -> bindLong(index, p.longOrNull ?: p.content.toLongOrNull())
            else -> bindString(index, p.content)
        }
    }

    /** Rows whose parent never arrived (say, a check-in for a deleted habit) are dropped. */
    private fun dropOrphans() {
        val orphans = driver.executeQuery(null, "PRAGMA foreign_key_check", { c ->
            val list = mutableListOf<Pair<String, Long>>()
            while (c.next().value) {
                val rowid = c.getLong(1)
                if (rowid != null) list += c.getString(0)!! to rowid
            }
            QueryResult.Value(list)
        }, 0).value
        for ((table, rowid) in orphans) {
            driver.execute(null, "DELETE FROM \"$table\" WHERE rowid = ?", 1) { bindLong(0, rowid) }
        }
    }
}