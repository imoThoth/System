package com.personalsystem.desktop

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutostartTest {
    private val dir = Files.createTempDirectory("autostart").toFile().apply { deleteOnExit() }
    private val entry = dir.resolve("config/autostart/system-app.desktop")
    private val marker = dir.resolve("data/autostart-added")

    @Test
    fun notFromGradleRun() {
        assertFalse(Autostart.addOnce(launcher = null, entry = entry, marker = marker))
        assertFalse(entry.exists())
    }

    @Test
    fun theInstalledAppAddsItselfOnce() {
        assertTrue(Autostart.addOnce("/opt/system-app/bin/system-app", entry, marker))
        assertTrue(entry.readText().contains("Exec=\"/opt/system-app/bin/system-app\""))
        assertFalse(Autostart.addOnce("/opt/system-app/bin/system-app", entry, marker))
    }

    @Test
    fun turnedOffStaysOff() {
        Autostart.addOnce("/opt/system-app/bin/system-app", entry, marker)
        entry.delete()
        assertFalse(Autostart.addOnce("/opt/system-app/bin/system-app", entry, marker))
        assertFalse(entry.exists())
    }
}