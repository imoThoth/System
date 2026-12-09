package com.personalsystem.app.sync

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personalsystem.data.SyncedDatabase
import io.ktor.client.HttpClient
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

/** What the Sync screen shows under the buttons. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data class Working(val what: String) : SyncStatus
    data class Done(val message: String) : SyncStatus
    data class Failed(val message: String) : SyncStatus
}

/**
 * Sync for the UI: the saved settings, the engine built from them, and what happened last.
 * [dataVersion] goes up when a pull changed local data, so the app can reload its screens.
 */
class SyncStore(
    private val database: SyncedDatabase,
    private val settingsStore: SyncSettingsStore,
    private val io: CoroutineContext,
    private val clock: () -> Long,
    private val client: HttpClient = HttpClient(),
) {
    var settings by mutableStateOf(settingsStore.load())
        private set
    var status by mutableStateOf<SyncStatus>(SyncStatus.Idle)
        private set
    var lastSyncedAt by mutableStateOf(database.syncQueries.stateValue("lastSyncedAt").executeAsOneOrNull()?.toLongOrNull())
        private set
    var dataVersion by mutableIntStateOf(0)
        private set

    private var engine: SyncEngine? = settings?.let(::engineFor)

    private fun engineFor(s: SyncSettings) = SyncEngine(database, HttpSyncApi(s.serverUrl, s.token, client), clock, io)

    /** Checks and saves the settings. Returns a problem to show, or null if saved. An empty token keeps the saved one. */
    fun save(serverUrl: String, token: String): String? {
        val url = serverUrl.trim().trimEnd('/')
        val newToken = token.trim().ifEmpty { settings?.token.orEmpty() }
        if (!url.startsWith("http://") && !url.startsWith("https://")) return "The address starts with http:// or https://"
        if (newToken.length < 32) return "The token is at least 32 characters: it's SYNC_TOKEN in sync-server/.env."
        val saved = SyncSettings(url, newToken)
        settingsStore.save(saved)
        settings = saved
        engine = engineFor(saved)
        status = SyncStatus.Done("Saved.")
        return null
    }

    fun forget() {
        settingsStore.clear()
        settings = null
        engine = null
        status = SyncStatus.Idle
    }

    /** Is the server there, and does it accept the token? Changes nothing. */
    suspend fun test() {
        val s = settings ?: return
        val api = HttpSyncApi(s.serverUrl, s.token, client)
        status = SyncStatus.Working("Checking…")
        status = if (!api.health()) {
            SyncStatus.Failed("Can't reach ${s.serverUrl}. Is Tailscale on, and the server running?")
        } else {
            try {
                api.pull(since = 0, limit = 1)
                SyncStatus.Done("Connected. The server accepts the token.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure(e)
            }
        }
    }

    /** Pushes and pulls. Does nothing if sync isn't set up or a sync is already showing as running. */
    suspend fun syncNow() {
        val e = engine ?: return
        if (status is SyncStatus.Working) return
        status = SyncStatus.Working("Syncing…")
        status = try {
            val report = e.sync()
            lastSyncedAt = e.lastSyncedAt()
            if (report.applied > 0) dataVersion++
            if (report.pushed == 0 && report.applied == 0) SyncStatus.Done("Up to date.")
            else SyncStatus.Done("Sent ${report.pushed}, received ${report.applied}.")
        } catch (c: CancellationException) {
            throw c
        } catch (x: Exception) {
            failure(x)
        }
    }

    private fun failure(e: Exception): SyncStatus.Failed = when {
        e is SyncException && e.status == 401 -> SyncStatus.Failed("The server refused the token.")
        e is SyncException -> SyncStatus.Failed("The server said: ${e.message}")
        else -> SyncStatus.Failed("Can't reach the server. Is Tailscale on? (${e.message ?: e::class.simpleName})")
    }
}