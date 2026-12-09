package com.personalsystem.data

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** A real version-1 file (the 1.db snapshot) upgrades to version 2 and keeps its data. */
class MigrationTest {
    @Test
    fun aVersion1FileUpgradesAndMarksItsDataForTheFirstSync() {
        val file = Files.createTempFile("system-v1", ".db").toFile().apply { deleteOnExit() }
        Files.copy(Path.of("src/commonMain/sqldelight/databases/1.db"), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { connection ->
            connection.createStatement().use { s ->
                s.execute("PRAGMA user_version = 1")
                s.execute("INSERT INTO badge (badge_id, earned_at) VALUES ('streak-7', 1)")
            }
        }

        val db = DesktopDatabase.open(file)

        assertEquals(mapOf("streak-7" to 1L), ProgressRepository(db).earnedBadges())
        assertEquals(listOf("badge" to "streak-7"), db.syncQueries.dirty(100L).executeAsList().map { it.type to it.id })
        assertNotNull(db.syncQueries.stateValue("deviceId").executeAsOneOrNull())
    }
}