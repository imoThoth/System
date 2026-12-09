package com.personalsystem.app.sync

import app.cash.sqldelight.db.QueryResult
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.SyncedDatabase
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Two devices and a fake server: what you change on one shows up on the other. */
class SyncEngineTest {
    private val server = FakeSyncServer()
    private val phone = DesktopDatabase.inMemory()
    private val desktop = DesktopDatabase.inMemory()
    private var now = 1_000L
    private val phoneSync = SyncEngine(phone, server, clock = { now })
    private val desktopSync = SyncEngine(desktop, server, clock = { now })

    private fun SyncedDatabase.sql(sql: String) { driver.execute(null, sql, 0) }

    private fun SyncedDatabase.text(sql: String): String? =
        driver.executeQuery(null, sql, { c -> QueryResult.Value(if (c.next().value) c.getString(0) else null) }, 0).value

    private fun SyncedDatabase.count(sql: String): Long =
        driver.executeQuery(null, sql, { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    private fun SyncedDatabase.addHabit(id: String, title: String) =
        sql("INSERT INTO item (id, type_id, title, frequency) VALUES ('$id', 'habit', '$title', 'DAILY')")

    private fun SyncedDatabase.stamp(type: String, id: String, at: Long) =
        sql("UPDATE sync_entity SET updated_at = $at WHERE type = '$type' AND id = '$id'")

    private fun sync(engine: SyncEngine) = runBlocking { engine.sync() }

    @Test
    fun aChangeOnThePhoneShowsUpOnTheDesktop() {
        phone.addHabit("h1", "Read")
        phone.sql("INSERT INTO check_in (item_id, day, hour) VALUES ('h1', 20000, 0)")

        sync(phoneSync)
        sync(desktopSync)

        assertEquals("Read", desktop.text("SELECT title FROM item WHERE id = 'h1'"))
        assertEquals(1, desktop.count("SELECT count(*) FROM check_in"))
    }

    @Test
    fun nothingIsPushedTwice() {
        phone.addHabit("h1", "Read")

        assertEquals(1, sync(phoneSync).pushed)
        assertEquals(0, sync(phoneSync).pushed)
        assertEquals(0, sync(desktopSync).pushed)
        assertEquals(0, sync(desktopSync).pushed, "what the desktop pulled isn't sent back")
    }

    @Test
    fun aDeleteTravels() {
        phone.addHabit("h1", "Read")
        sync(phoneSync)
        sync(desktopSync)

        phone.sql("DELETE FROM item WHERE id = 'h1'")
        sync(phoneSync)
        sync(desktopSync)

        assertNull(desktop.text("SELECT title FROM item WHERE id = 'h1'"))
    }

    @Test
    fun theMostRecentEditWinsOnBothDevices() {
        phone.addHabit("h1", "Read")
        sync(phoneSync)
        sync(desktopSync)

        // Fixed times, both later than the first edit's real clock time; the phone's is the newer.
        desktop.sql("UPDATE item SET title = 'Desktop edit' WHERE id = 'h1'")
        desktop.stamp("item", "h1", 9_000_000_000_000)
        phone.sql("UPDATE item SET title = 'Phone edit' WHERE id = 'h1'")
        phone.stamp("item", "h1", 9_000_000_000_500)

        sync(desktopSync) // the older edit reaches the server first
        sync(phoneSync)   // the newer one replaces it
        sync(desktopSync) // and comes back down

        assertEquals("Phone edit", desktop.text("SELECT title FROM item WHERE id = 'h1'"))
        assertEquals("Phone edit", phone.text("SELECT title FROM item WHERE id = 'h1'"))
    }

    @Test
    fun manyChangesArriveAcrossSeveralPages() {
        val smallPages = SyncEngine(desktop, server, clock = { now }, pushBatch = 3, pullLimit = 2)
        repeat(7) { phone.sql("INSERT INTO badge (badge_id, earned_at) VALUES ('b$it', $it)") }

        sync(SyncEngine(phone, server, clock = { now }, pushBatch = 3))
        sync(smallPages)

        assertEquals(7, server.count)
        assertEquals(7, desktop.count("SELECT count(*) FROM badge"))
    }

    @Test
    fun theCursorAndLastSyncTimeAreKept() {
        phone.addHabit("h1", "Read")
        assertNull(phoneSync.lastSyncedAt())

        now = 42_000
        sync(phoneSync)

        assertEquals(42_000, phoneSync.lastSyncedAt())
        assertNotNull(phone.text("SELECT value FROM sync_state WHERE key = 'cursor'"))
        assertEquals(0, sync(phoneSync).pulled, "nothing new after the cursor")
    }
}