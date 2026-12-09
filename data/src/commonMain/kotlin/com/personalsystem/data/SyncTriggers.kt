package com.personalsystem.data

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.SqlDriver

/**
 * Triggers that mark every change to a synced table as changed (dirty) in sync_entity,
 * unless pulled records are being applied (a row in sync_applying).
 *
 * They are installed from code each time the database opens, because SQLDelight's
 * parser cannot read NEW/OLD inside trigger bodies. Dropping and recreating them on
 * every open means a changed mapping here takes effect without a migration.
 *
 * To sync a new table: add one Watch line. To stop syncing one: remove its line
 * (its old triggers are dropped by name through [retired]).
 */
object SyncTriggers {
    /** A table whose rows belong to things of one sync [type]; [idColumns] joined by ':' give the thing's id. */
    internal class Watch(val table: String, val type: String, val idColumns: List<String>) {
        /** The id as an SQL expression, e.g. `NEW.item_id || ':' || NEW.day`, or without a row prefix. */
        fun key(row: String? = null): String =
            idColumns.joinToString(" || ':' || ") { if (row == null) it else "$row.$it" }
    }

    /** In order: for each type, its main table first, then the tables that hang off it. */
    internal val watched = listOf(
        Watch("task", "quest", listOf("id")),
        Watch("session", "quest", listOf("task_id")),
        Watch("reward", "reward", listOf("task_id")),
        Watch("part_status", "part.status", listOf("timetable_id", "week_index", "part")),
        Watch("campaign", "campaign", listOf("id")),
        Watch("campaign_week", "campaign", listOf("campaign_id")),
        Watch("campaign_run", "campaign.run", listOf("campaign_id")),
        Watch("review_check", "review.check", listOf("campaign_id", "after_days")),
        Watch("xp_event", "xp.event", listOf("event_key")),
        Watch("xp_loss", "xp.loss", listOf("event_key")),
        Watch("item_type", "item.type", listOf("id")),
        Watch("type_field", "item.type", listOf("type_id")),
        Watch("item", "item", listOf("id")),
        Watch("item_field", "item", listOf("item_id")),
        Watch("step", "item", listOf("item_id")),
        Watch("check_in", "check.in", listOf("item_id", "day", "hour")),
        Watch("badge", "badge", listOf("badge_id")),
    )

    /** Tables that used to be watched; their triggers are dropped on open. */
    private val retired = listOf<String>()

    private val events = listOf("INSERT" to "NEW", "UPDATE" to "NEW", "DELETE" to "OLD")

    private const val NOW_MS = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"

    fun statements(): List<String> = buildList {
        for (table in retired + watched.map { it.table }) {
            for ((event, _) in events) add("DROP TRIGGER IF EXISTS sync_${table}_${event.lowercase()}")
        }
        for (w in watched) {
            for ((event, row) in events) {
                val id = w.key(row)
                // Always later than the version this device last saw of the thing, even within the
                // same millisecond or if another device's clock runs ahead, so a new edit always wins.
                val stamp = "MAX($NOW_MS, COALESCE((SELECT updated_at + 1 FROM sync_entity " +
                        "WHERE type = '${w.type}' AND id = $id), 0))"
                add(
                    """
                    CREATE TRIGGER sync_${w.table}_${event.lowercase()} AFTER $event ON ${w.table}
                    WHEN NOT EXISTS (SELECT 1 FROM sync_applying)
                    BEGIN
                        INSERT OR REPLACE INTO sync_entity (type, id, updated_at, device_id, dirty)
                        VALUES ('${w.type}', $id, $stamp, (SELECT value FROM sync_state WHERE key = 'deviceId'), 1);
                    END
                    """.trimIndent()
                )
            }
        }
    }

    /** Call right after opening (and migrating) the database. */
    fun install(driver: SqlDriver, db: Transacter) {
        db.transaction {
            statements().forEach { driver.execute(null, it, 0) }
        }
    }
}