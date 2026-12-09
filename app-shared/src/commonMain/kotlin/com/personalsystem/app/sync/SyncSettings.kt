package com.personalsystem.app.sync

/** Where the sync server is and the token for it. */
data class SyncSettings(val serverUrl: String, val token: String)

/** Keeps the sync settings on this device. Each platform stores them its own safe way. */
interface SyncSettingsStore {
    /** The saved settings, or null if sync hasn't been set up. */
    fun load(): SyncSettings?

    fun save(settings: SyncSettings)

    fun clear()
}