package com.personalsystem.app.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.app.deviceEpochDay
import com.personalsystem.app.deviceTimeOfDay
import com.personalsystem.ui.CheckMark
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled
import kotlinx.coroutines.launch

/**
 * The small round badge in the top bar: a check when synced, "…" while syncing,
 * "!" if the last sync failed, "+" before sync is set up. Tap to open [SyncPanel].
 */
@Composable
fun SyncBadge(store: SyncStore, onClick: () -> Unit) {
    val status = store.status
    val (background, label) = when {
        store.settings == null -> GameColors.White to "+"
        status is SyncStatus.Working -> GameColors.Sun to "…"
        status is SyncStatus.Failed -> GameColors.Tomato to "!"
        else -> GameColors.Mint to null
    }
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(background)
            .border(2.dp, GameColors.White, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (label == null) CheckMark(GameColors.Ink, Modifier.size(18.dp))
        else GameText(label, size = 16.sp, weight = FontWeight.Black, color = GameColors.Ink)
    }
}

/** What the badge opens: when it last synced, Sync now, and the server settings folded away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncPanel(store: SyncStore, now: Long, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val setUp = store.settings != null
    var showSettings by remember { mutableStateOf(!setUp) }
    var url by remember { mutableStateOf(store.settings?.serverUrl ?: "http://homeserver:8090") }
    var token by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }
    val status = store.status

    // Swallows taps on the panel itself, so only taps outside it close it.
    GameCard(modifier.clickable(remember { MutableInteractionSource() }, indication = null) {}) {
        if (setUp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    GameText(
                        if (status is SyncStatus.Working) "Syncing…" else lastSynced(store.lastSyncedAt, now),
                        weight = FontWeight.Black,
                    )
                    if (status is SyncStatus.Failed) GameText(status.message, size = 13.sp, color = GameColors.Tomato)
                }
                GameButton("Sync now", { scope.launch { store.syncNow() } }, background = GameColors.Mint)
            }
        } else {
            GameText("Sync isn't set up on this device.", weight = FontWeight.Black)
        }

        GameText(
            if (showSettings) "▾ Server settings" else "▸ Server settings",
            Modifier.fillMaxWidth().clickable(role = Role.Button) { showSettings = !showSettings },
            size = 13.sp,
            color = GameColors.Muted,
        )

        if (showSettings) {
            Labeled("Server address") {
                GameTextField(url, { url = it }, Modifier.fillMaxWidth(), placeholder = "http://homeserver:8090")
            }
            Labeled(if (setUp) "Token (saved: leave empty to keep it)" else "Token") {
                GameTextField(token, { token = it }, Modifier.fillMaxWidth(), placeholder = "SYNC_TOKEN from sync-server/.env")
            }
            problem?.let { GameText(it, size = 13.sp, color = GameColors.Tomato) }
            // Results of Save and Test connection show here, not in the top line.
            if (status is SyncStatus.Done) GameText(status.message, size = 13.sp, color = GameColors.Leaf)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Save", {
                    problem = store.save(url, token)
                    if (problem == null) token = ""
                }, background = GameColors.Sun)
                if (setUp) {
                    GameButton("Test connection", { scope.launch { store.test() } })
                    GameButton("Forget", { store.forget(); token = ""; problem = null })
                }
            }
        }
    }
}

private fun lastSynced(at: Long?, now: Long): String {
    if (at == null) return "Not synced yet"
    if (deviceEpochDay(at) == deviceEpochDay(now)) return "Synced today at ${deviceTimeOfDay(at)}"
    val days = maxOf(1L, (now - at) / 86_400_000L)
    return "Synced $days day${if (days == 1L) "" else "s"} ago"
}