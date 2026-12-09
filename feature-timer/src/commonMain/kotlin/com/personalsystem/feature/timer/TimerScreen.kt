@file:OptIn(ExperimentalLayoutApi::class)

package com.personalsystem.feature.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.FreeTimer
import com.personalsystem.core.Part
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.ListDetail
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.isCompact
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * The timer. [selectedQuestId] null means the free timer. [now] comes from the app's clock so every
 * screen agrees. [timeOfDay] turns epoch milliseconds into "16:05" in your time zone.
 * Laptop: the list and the fight side by side. Phone: the fight, with ‹ Back to the list.
 */
@Composable
fun TimerScreen(
    quests: List<Task>,
    timetableTitles: Map<String, String>,
    now: Long,
    selectedQuestId: String?,
    onSelectQuest: (String?) -> Unit,
    onStart: (String) -> Unit,
    onPause: (String) -> Unit,
    onDeleteSession: (taskId: String, sessionId: String) -> Unit,
    timeOfDay: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    val open = quests.filter { !it.isDone }
    val selected = open.firstOrNull { it.id == selectedQuestId }
    var showingList by remember { mutableStateOf(false) }

    ListDetail(
        showDetail = !showingList,
        onBack = { showingList = true },
        modifier = modifier,
        listWidth = 300.dp,
        list = { m ->
            Column(m.verticalScroll(rememberScrollState()).padding(end = 6.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GameCard(Modifier.fillMaxWidth()) {
                    SectionTitle("Open quests")
                    if (open.isEmpty()) GameText("No open quests. Add one on the quest board.", color = GameColors.Muted)
                    open.forEach { q ->
                        QuestTile(q, timetableTitles, now, on = q.id == selected?.id) { onSelectQuest(q.id); showingList = false }
                    }
                }
                GameButton(
                    if (selected == null) "Free timer" else "Start a free timer",
                    { onSelectQuest(null); showingList = false },
                    Modifier.fillMaxWidth(),
                    background = if (selected == null) GameColors.Mint else GameColors.White,
                )
                GameText("Free timers are just timers: no quest, no XP.", size = 12.sp, color = GameColors.Muted)
            }
        },
        detail = { m ->
            Column(m.verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                if (selected != null) {
                    BossFight(selected, timetableTitles, now, onStart, onPause)
                    Sessions(selected, now, timeOfDay, onDeleteSession)
                } else {
                    FreeTimerPanel()
                }
            }
        },
    )
}

@Composable
private fun QuestTile(task: Task, titles: Map<String, String>, now: Long, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val remaining = task.countdown.remaining(now)
    Column(
        Modifier.fillMaxWidth()
            .background(if (on) Color(0xFFFFF0C2) else GameColors.White, shape)
            .border(2.dp, if (on) GameColors.Ink else Color(0xFFE4DCC8), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row {
            GameText(task.name, weight = FontWeight.Black, modifier = Modifier.weight(1f))
            GameText(if (task.countdown.isRunning) "${clock(remaining)} ▶" else clock(remaining), size = 12.sp)
        }
        GameText(linkLabel(task.link, titles), size = 12.sp, color = GameColors.Muted)
        GameBar(1f - remaining.toFloat() / task.countdown.lengthMillis, linkColor(task.link), height = 8.dp)
    }
}

/** The big countdown: smaller on a phone so "25:00" fits. */
private val bigClock @Composable get() = if (isCompact) 72.sp else 104.sp

@Composable
private fun BossFight(task: Task, titles: Map<String, String>, now: Long, onStart: (String) -> Unit, onPause: (String) -> Unit) {
    val length = task.countdown.lengthMillis
    val remaining = task.countdown.remaining(now)
    val running = task.countdown.isRunning

    GameCard(Modifier.fillMaxWidth(), background = GameColors.Tomato) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GameChip("Active quest", GameColors.Ink, GameColors.White)
            GameChip(linkLabel(task.link, titles), GameColors.White)
            GameChip("Reward +${task.reward.minutes} XP at 0", GameColors.Sun)
        }
        GameText(task.name, size = if (isCompact) 24.sp else 32.sp, display = true)
        FlowRow(verticalArrangement = Arrangement.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            GameText(clock(remaining), size = bigClock, display = true)
            GameText("left of ${clock(length)}", size = 18.sp, weight = FontWeight.Black, modifier = Modifier.padding(bottom = 16.dp).align(Alignment.Bottom))
        }
        GameText("Quest health", size = 12.sp, weight = FontWeight.Black)
        GameBar(remaining.toFloat() / length, GameColors.Sun, height = 28.dp, track = Color(0xFF7A1F0C))
        GameText("${clock(length - remaining)} dealt over ${task.countdown.sessions.size} sessions", size = 14.sp, weight = FontWeight.Black)
        if (running) {
            GameButton("Pause", { onPause(task.id) }, background = GameColors.Ink, contentColor = GameColors.White)
        } else {
            GameButton(if (task.countdown.sessions.isEmpty()) "Start the fight" else "Resume", { onStart(task.id) }, background = GameColors.Ink, contentColor = GameColors.White)
        }
        GameText("Only 0 clears this quest. Then ${task.reward.minutes} min of XP lands${rewardTarget(task.link, titles)}.", size = 14.sp)
    }
}

@Composable
private fun Sessions(task: Task, now: Long, timeOfDay: (Long) -> String, onDeleteSession: (String, String) -> Unit) {
    var armed by remember(task.id) { mutableStateOf<String?>(null) }
    GameCard(Modifier.fillMaxWidth()) {
        SectionTitle("Sessions")
        GameText("Delete one and its time goes back on the countdown", size = 13.sp, color = GameColors.Muted)
        if (task.countdown.sessions.isEmpty()) GameText("No sessions yet. Press Start the fight to begin.", color = GameColors.Muted)
        task.countdown.sessions.sortedByDescending { it.startedAt }.forEach { s ->
            val shape = RoundedCornerShape(12.dp)
            FlowRow(
                Modifier.fillMaxWidth()
                    .background(if (s.isRunning) Color(0xFFF0FBF8) else GameColors.White, shape)
                    .border(2.dp, Color(0xFFE4DCC8), shape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GameText("${timeOfDay(s.startedAt)} – ${s.endedAt?.let(timeOfDay) ?: "now"}", modifier = Modifier.align(Alignment.CenterVertically))
                if (s.isRunning) GameChip("Running", GameColors.Mint)
                GameText(clock(s.duration(now)), weight = FontWeight.Black, modifier = Modifier.align(Alignment.CenterVertically))
                if (!s.isRunning) {
                    val isArmed = armed == s.id
                    GameButton(
                        if (isArmed) "Press again" else "Delete",
                        { if (isArmed) { onDeleteSession(task.id, s.id); armed = null } else armed = s.id },
                        background = if (isArmed) GameColors.Tomato else Color(0xFFFFE1D9),
                    )
                }
            }
        }
    }
}

internal fun linkLabel(link: TaskLink, titles: Map<String, String>): String = when (link) {
    TaskLink.Standalone -> "Side quest"
    is TaskLink.SelfDevelopment -> titles[link.itemId] ?: "Self development"
    is TaskLink.Timetable -> "${titles[link.timetableId] ?: link.timetableId} · ${link.part.name.lowercase().replaceFirstChar(Char::uppercase)}"
}

private fun rewardTarget(link: TaskLink, titles: Map<String, String>): String = when (link) {
    TaskLink.Standalone -> ""
    is TaskLink.SelfDevelopment -> " on ${titles[link.itemId] ?: "self development"}"
    is TaskLink.Timetable -> " on ${titles[link.timetableId] ?: link.timetableId}'s ${link.part.name.lowercase()}"
}

private fun linkColor(link: TaskLink): Color = when (link) {
    TaskLink.Standalone -> Color(0xFF8A8A84)
    is TaskLink.SelfDevelopment -> GameColors.Teal
    is TaskLink.Timetable -> when (link.part) {
        Part.THEORY -> GameColors.Cobalt
        Part.PRACTICAL -> GameColors.Tomato
        Part.RESEARCH -> GameColors.Leaf
    }
}

internal fun clock(millis: Long): String {
    val s = (millis + 999) / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** The free timer from phase 0: a plain countdown, not saved anywhere. */
@Composable
private fun FreeTimerPanel() {
    val ticker = remember { TimeSource.Monotonic.markNow() }
    var now by remember { mutableLongStateOf(0L) }
    var minutes by remember { mutableLongStateOf(25L) }
    var timer by remember { mutableStateOf<FreeTimer?>(null) }
    var sessionCount by remember { mutableLongStateOf(0L) }

    val running = timer?.countdown?.isRunning == true
    LaunchedEffect(running) {
        while (running) {
            now = ticker.elapsedNow().inWholeMilliseconds
            timer = timer?.let { it.copy(countdown = it.countdown.tick(now)) }
            delay(200)
        }
    }

    val t = timer
    val length = t?.countdown?.lengthMillis ?: (minutes * 60_000)
    val remaining = t?.countdown?.remaining(now) ?: length
    val finished = t?.countdown?.isFinished == true
    val onColor = if (t == null) GameColors.White else GameColors.Ink

    GameCard(Modifier.fillMaxWidth(), background = if (t == null) GameColors.Grape else GameColors.Mint) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GameChip("Free timer", GameColors.White)
            GameChip("No quest · no XP", GameColors.Ink, GameColors.White)
        }
        GameText(if (finished) "Time's up!" else if (t == null) "How long?" else "Just a timer", size = 30.sp, color = onColor, display = true)
        GameText(clock(remaining), size = bigClock, color = onColor, display = true)
        if (t == null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FreeTimer.QUICK_PICKS_MINUTES.forEach { m ->
                    val on = m == minutes
                    GameButton("$m min", { minutes = m }, background = if (on) GameColors.Sun else GameColors.White, tilt = if (on) -3f else 0f)
                }
            }
            GameButton("Start", {
                now = ticker.elapsedNow().inWholeMilliseconds
                sessionCount++
                timer = FreeTimer.create(minutes).let { it.copy(countdown = it.countdown.start("free-$sessionCount", now)) }
            }, background = GameColors.Ink, contentColor = GameColors.White)
        } else {
            GameBar(1f - remaining.toFloat() / length, GameColors.Ink, height = 24.dp, track = GameColors.White)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    finished -> GameButton("New free timer", { timer = null }, background = GameColors.Sun)
                    running -> GameButton("Pause", { timer = t.copy(countdown = t.countdown.pause(ticker.elapsedNow().inWholeMilliseconds)) }, background = GameColors.Ink, contentColor = GameColors.White)
                    else -> {
                        GameButton("Resume", {
                            now = ticker.elapsedNow().inWholeMilliseconds
                            sessionCount++
                            timer = t.copy(countdown = t.countdown.start("free-$sessionCount", now))
                        }, background = GameColors.Ink, contentColor = GameColors.White)
                        GameButton("Stop", { timer = null })
                    }
                }
            }
        }
        GameText("Stops at 0 and adds nothing anywhere.", size = 14.sp, color = onColor)
    }
}