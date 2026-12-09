package com.personalsystem.android

import android.app.Application
import com.personalsystem.data.AndroidDatabase
import com.personalsystem.data.SyncedDatabase

/** Lives as long as the app: one database and one notifier, shared by every screen. */
class SystemApplication : Application() {
    val db: SyncedDatabase by lazy { AndroidDatabase.open(this) }
    val notifier: AndroidNotifier by lazy { AndroidNotifier(this) }
}