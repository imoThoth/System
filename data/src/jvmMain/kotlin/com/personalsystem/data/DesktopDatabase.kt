package com.personalsystem.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.personalsystem.data.db.SystemDatabase
import java.io.File
import java.util.Properties

object DesktopDatabase {
    /** ~/.local/share/system-app/system.db, the usual place for app data on Linux. */
    fun defaultFile(): File {
        val base = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(System.getProperty("user.home"), ".local/share")
        return File(base, "system-app/system.db").also { it.parentFile.mkdirs() }
    }

    fun open(file: File = defaultFile()): SyncedDatabase = SyncedDatabase.open(driver("jdbc:sqlite:${file.absolutePath}"))

    /** A throwaway database for tests. */
    fun inMemory(): SyncedDatabase = SyncedDatabase.open(driver(JdbcSqliteDriver.IN_MEMORY))

    private fun driver(url: String) = JdbcSqliteDriver(
        url = url,
        // SQLite ignores REFERENCES ... ON DELETE CASCADE unless foreign keys are switched on.
        properties = Properties().apply { put("foreign_keys", "true") },
        // Creates the tables on first run, and migrates older files.
        schema = SystemDatabase.Schema,
    )
}