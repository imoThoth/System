package com.personalsystem.desktop

import com.personalsystem.data.DesktopDatabase
import java.io.File

/**
 * Starts the installed app at login, through ~/.config/autostart. It does this once: if you
 * turn it off or delete the entry later, it stays off.
 */
object Autostart {
    /** The installed launcher. jpackage sets this property; `./gradlew run` doesn't. */
    fun installedLauncher(): String? = System.getProperty("jpackage.app-path")?.takeIf { File(it).exists() }

    fun entryFile(): File {
        val base = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File(System.getProperty("user.home"), ".config")
        return File(base, "autostart/system-app.desktop")
    }

    /** Remembers that the entry was added once, next to the database. */
    fun markerFile(): File = File(DesktopDatabase.defaultFile().parentFile, "autostart-added")

    fun entry(launcher: String): String = """
        [Desktop Entry]
        Type=Application
        Name=System
        Comment=You do not rise to the level of your goals, you fall to the level of your systems.
        Exec="$launcher"
        Terminal=false
        X-GNOME-Autostart-enabled=true
    """.trimIndent() + "\n"

    /** Adds the entry the first time the installed app runs. Returns true if it did. */
    fun addOnce(
        launcher: String? = installedLauncher(),
        entry: File = entryFile(),
        marker: File = markerFile(),
    ): Boolean {
        if (launcher == null || marker.exists()) return false
        entry.parentFile.mkdirs()
        entry.writeText(entry(launcher))
        marker.parentFile.mkdirs()
        marker.writeText("Autostart entry added. Delete this file to have it added again.\n")
        return true
    }
}