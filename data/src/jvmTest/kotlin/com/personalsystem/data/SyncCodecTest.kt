package com.personalsystem.data

import app.cash.sqldelight.db.SqlDriver
import com.personalsystem.data.db.SystemDatabase

/**
 * The app's database, plus the driver underneath it. Everything that takes a SystemDatabase
 * still accepts this; sync needs the driver for its table-by-table SQL.
 */
class SyncedDatabase private constructor(
    val driver: SqlDriver,
    db: SystemDatabase,
) : SystemDatabase by db {
    companion object {
        /** Opens (and migrates) the database through [driver], then installs the sync triggers. */
        fun open(driver: SqlDriver): SyncedDatabase {
            val db = SystemDatabase(driver)
            SyncTriggers.install(driver, db)
            return SyncedDatabase(driver, db)
        }
    }
}