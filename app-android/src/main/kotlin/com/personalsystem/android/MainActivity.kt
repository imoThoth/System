package com.personalsystem.android

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.personalsystem.app.App
import com.personalsystem.app.sync.AndroidSyncSettingsStore
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val app = application as SystemApplication
        val syncSettings = AndroidSyncSettingsStore(app)
        setContent { App(app.db, app.notifier, syncSettings, Dispatchers.IO) }
    }
}