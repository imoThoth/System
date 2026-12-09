package com.personalsystem.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.personalsystem.data.db.SystemDatabase

/**
 * The database on Android: the app's private system.db. The same schema and migrations as the
 * desktop: Android's open helper runs SystemDatabase.Schema.migrate when the version goes up.
 */
object AndroidDatabase {
    fun open(context: Context, name: String = "system.db"): SystemDatabase {
        val driver = AndroidSqliteDriver(
            schema = SystemDatabase.Schema,
            context = context,
            name = name,
            callback = object : AndroidSqliteDriver.Callback(SystemDatabase.Schema) {
                // As on the desktop: SQLite ignores ON DELETE CASCADE unless foreign keys are on.
                override fun onOpen(db: SupportSQLiteDatabase) {
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
        // Same as the desktop: mark every change for syncing.
        return SystemDatabase(driver).also { SyncTriggers.install(driver, it) }
    }
}