package com.personalsystem.app.sync

import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopSyncSettingsStoreTest {
    private val file = Files.createTempDirectory("sync-settings").resolve("system-app/sync.properties").toFile()
    private val store = DesktopSyncSettingsStore(file)

    @Test
    fun nothingSavedMeansNotSetUp() {
        assertNull(store.load())
    }

    @Test
    fun savedSettingsComeBackAndOnlyYouCanReadThem() {
        val settings = SyncSettings("http://homeserver:8090", "t".repeat(32))
        store.save(settings)

        assertEquals(settings, store.load())
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file.toPath())))
    }

    @Test
    fun clearForgetsThem() {
        store.save(SyncSettings("http://homeserver:8090", "t".repeat(32)))
        store.clear()
        assertNull(store.load())
    }
}