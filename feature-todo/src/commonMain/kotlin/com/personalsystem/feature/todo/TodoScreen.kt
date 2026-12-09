@file:OptIn(ExperimentalLayoutApi::class)

package com.personalsystem.feature.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Dates
import com.personalsystem.core.Part
import com.personalsystem.core.Priority
import com.personalsystem.core.QuestBoard
import com.personalsystem.core.QuestDraft
import com.personalsystem.core.QuestView
import com.personalsystem.core.Repeat
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.ListDetail
import com.personalsystem.ui.LocalWidthClass
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.WidthClass
import com.personalsystem.ui.hardShadow
import com.personalsystem.ui.isCompact

/**
 * The quest board. It only gets data and callbacks; it never touches the database.
 * [timetableTitles] maps a timetable id to its title, for the link labels.
 * [onCreate] returns the new quest's id so the board can select it.
 * Laptop: views, list and detail side by side. Phone: the list, then a quest full screen.
 */
@Composable
fun TodoScreen(
    quests: List<Task>,
    timetableTitles: Map<String, String>,
    today: Long,
    now: Long,
    skillItems: Map<String, String>,
    onCreate: (QuestDraft.Result.Ready) -> String,
    onSave: (Task) -> Unit,
    onDelete: (String) -> Unit,
    onOpenInTimer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var view by remember { mutableStateOf(QuestView.ALL_OPEN) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val shown = QuestBoard.show(quests, view, today)
    val selected = quests.firstOrNull { it.id == selectedId }

    val detail: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            when {
                creating -> NewQuestForm(
                    timetables = timetableTitles,
                    skillItems = skillItems,
                    onCreate = { ready -> selectedId = onCreate(ready); creating = false },
                    onCancel = { creating = false },
                )
                selected == null -> GameCard(Modifier.fillMaxWidth()) { GameText("Pick a quest to see its details.", color = GameColors.Muted) }
                else -> QuestDetails(selected, timetableTitles, now, onSave, { id -> onDelete(id); selectedId = null }, onOpenInTimer)
            }
        }
    }
    val list: @Composable (Modifier, Boolean) -> Unit = { m, showViews ->
        QuestList(
            quests = quests, shown = shown, view = view, onView = { view = it }, today = today,
            titles = timetableTitles, now = now, selectedId = selectedId, showViews = showViews,
            onNew = { creating = true; selectedId = null },
            onPick = { selectedId = it; creating = false },
            modifier = m,
        )
    }

    if (LocalWidthClass.current == WidthClass.EXPANDED) {
        Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            GameCard(Modifier.width(250.dp)) {
                SectionTitle("Views")
                QuestView.entries.forEach { v ->
                    ViewRow(v.label, QuestBoard.count(quests, v, today), view == v) { view = v }
                }
            }
            Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                list(Modifier.weight(1f), false)
                detail(Modifier.weight(1f))
            }
        }
    } else {
        ListDetail(
            showDetail = creating || selected != null,
            onBack = { creating = false; selectedId = null },
            modifier = modifier,
            listWidth = 340.dp,
            list = { m -> list(m, true) },
            detail = detail,
        )
    }
}

@Composable
private fun QuestList(
    quests: List<Task>,
    shown: List<Task>,
    view: QuestView,
    onView: (QuestView) -> Unit,
    today: Long,
    titles: Map<String, String>,
    now: Long,
    selectedId: String?,
    showViews: Boolean,
    onNew: () -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameText("Quest board", size = if (isCompact) 28.sp else 40.sp, display = true)
            Spacer(Modifier.weight(1f))
            GameButton("+ New quest", onNew, background = GameColors.Sun)
        }
        if (showViews) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuestView.entries.forEach { v ->
                    val on = v == view
                    GameButton(
                        "${v.label} · ${QuestBoard.count(quests, v, today)}", { onView(v) },
                        background = if (on) GameColors.Ink else GameColors.White,
                        contentColor = if (on) GameColors.White else GameColors.Ink,
                    )
                }
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (shown.isEmpty()) {
                GameCard(Modifier.fillMaxWidth()) {
                    GameText(if (view == QuestView.COMPLETED) "No completed quests yet." else "No quests here. Press + New quest to add one.", color = GameColors.Muted)
                }
            }
            shown.forEachIndexed { i, task ->
                QuestRow(task, titles, now, selected = task.id == selectedId, tilt = TILTS[i % TILTS.size]) { onPick(task.id) }
            }
        }
    }
}

private val QuestView.label get() = when (this) {
    QuestView.ALL_OPEN -> "All open"
    QuestView.DUE_THIS_WEEK -> "Due this week"
    QuestView.COMPLETED -> "Completed"
}

private val TILTS = listOf(-0.6f, 0.4f, -0.3f, 0.5f, -0.4f)

@Composable
private fun ViewRow(label: String, count: Int, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .background(if (on) GameColors.Sun else Color.Transparent, shape)
            .border(2.dp, if (on) GameColors.Ink else Color.Transparent, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameText(label, weight = FontWeight.Black, modifier = Modifier.weight(1f))
        GameChip("$count", GameColors.White)
    }
}

@Composable
private fun QuestRow(task: Task, titles: Map<String, String>, now: Long, selected: Boolean, tilt: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val link = describe(task.link, titles)
    Row(
        Modifier.fillMaxWidth()
            .rotate(tilt)
            .hardShadow(if (selected) 5.dp else 3.dp, 14.dp)
            .background(if (selected) Color(0xFFFFF0C2) else link.tint, shape)
            .border(3.dp, GameColors.Ink, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(12.dp).height(56.dp).background(link.color, RoundedCornerShape(6.dp)).border(2.dp, GameColors.Ink, RoundedCornerShape(6.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GameText(task.name, weight = FontWeight.Black)
            GameText(listOf(link.label, dueLabel(task)).joinToString("  ·  "), size = 12.sp, color = GameColors.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameChip(task.priority.label, task.priority.color)
                GameChip("+${task.reward.minutes} XP", GameColors.Ink, GameColors.Sun)
            }
        }
        GameText(if (task.isDone) "Done" else clock(task.countdown.remaining(now)), weight = FontWeight.Black)
    }
}

/** How a link is shown: its label and colours. */
internal data class LinkLook(val label: String, val color: Color, val tint: Color)

internal fun describe(link: TaskLink, titles: Map<String, String>): LinkLook = when (link) {
    TaskLink.Standalone -> LinkLook("Side quest", Color(0xFF8A8A84), GameColors.Track)
    is TaskLink.SelfDevelopment -> LinkLook(titles[link.itemId] ?: "Self development", GameColors.Teal, Color(0xFFD8F3EC))
    is TaskLink.Timetable -> {
        val title = titles[link.timetableId] ?: link.timetableId
        when (link.part) {
            Part.THEORY -> LinkLook("$title · Theory", GameColors.Cobalt, Color(0xFFE4EAFF))
            Part.PRACTICAL -> LinkLook("$title · Practical", GameColors.Tomato, Color(0xFFFFE1D9))
            Part.RESEARCH -> LinkLook("$title · Research", GameColors.Leaf, Color(0xFFDDF2E3))
        }
    }
}

internal val Priority.label get() = name.lowercase().replaceFirstChar { it.uppercase() }
internal val Priority.color get() = when (this) {
    Priority.HIGH -> GameColors.Tomato
    Priority.MEDIUM -> GameColors.Sun
    Priority.LOW -> GameColors.White
}

internal fun dueLabel(task: Task): String = when {
    task.repeat != Repeat.NONE -> "Repeats ${task.repeat.name.lowercase()}"
    task.dueEpochDay != null -> "Due ${Dates.short(task.dueEpochDay!!)}"
    else -> "No due date"
}

internal fun clock(millis: Long): String {
    val s = (millis + 999) / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}