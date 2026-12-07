package com.personalsystem.desktop

import com.personalsystem.core.Notifier

/** Adapter: desktop notifications through Ubuntu's notify-send. Does nothing if it isn't installed. */
class DesktopNotifier : Notifier {
    override fun notify(title: String, message: String) {
        runCatching {
            ProcessBuilder("notify-send", "--app-name=System", "--urgency=normal", title, message).start()
        }
    }
}