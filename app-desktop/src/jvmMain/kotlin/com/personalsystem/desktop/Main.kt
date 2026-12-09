package com.personalsystem.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.personalsystem.app.App
import com.personalsystem.data.DesktopDatabase

fun main() {
    // When running from the installed .deb, start at login (once; turning it off keeps it off).
    Autostart.addOnce()
    val db = DesktopDatabase.open()
    val notifier = DesktopNotifier()

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "System",
            state = rememberWindowState(size = DpSize(1280.dp, 820.dp)),
        ) {
            App(db, notifier)
        }
    }
}