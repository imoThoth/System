package com.personalsystem.app.sync

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.Properties

/**
 * ~/.config/system-app/sync.properties, readable by you only (600).
 * Outside the repo and outside the database, so the token is never committed or synced.
 */
class DesktopSyncSettingsStore(private val file: File = defaultFile()) : SyncSettingsStore {
    override fun load(): SyncSettings? {
        if (!file.exists()) return null
        val props = Properties().apply { file.inputStream().use { load(it) } }
        val url = props.getProperty("serverUrl")?.takeIf { it.isNotBlank() } ?: return null
        val token = props.getProperty("token")?.takeIf { it.isNotBlank() } ?: return null
        return SyncSettings(url, token)
    }

    override fun save(settings: SyncSettings) {
        file.parentFile.mkdirs()
        if (!file.exists()) {
            // Created as 600 from the start, so the token is never readable by others, even briefly.
            Files.createFile(file.toPath(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
        }
        val props = Properties().apply {
            setProperty("serverUrl", settings.serverUrl)
            setProperty("token", settings.token)
        }
        file.outputStream().use { props.store(it, "System app sync settings. Keep private.") }
    }

    override fun clear() {
        file.delete()
    }

    companion object {
        fun defaultFile(): File {
            val base = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }?.let(::File)
                ?: File(System.getProperty("user.home"), ".config")
            return File(base, "system-app/sync.properties")
        }
    }
}