package com.personalsystem.feature.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.hardShadow

/**
 * The quest board. It only gets data and callbacks; it never touches the database.
 * [timetableTitles] maps a timetable id to its title, for the link labels.
 * [onCreate] returns the new quest's id so the board can select it.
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

    Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        GameCard(Modifier.width(250.dp)) {
            SectionTitle("Views")
            ViewRow("All open", QuestBoard.count(quests, QuestView.ALL_OPEN, today), view == QuestView.ALL_OPEN) { view = QuestView.ALL_OPEN }
            ViewRow("Due this week", QuestBoard.count(quests, QuestView.DUE_THIS_WEEK, today), view == QuestView.DUE_THIS_WEEK) { view = QuestView.DUE_THIS_WEEK }
            ViewRow("Completed", QuestBoard.count(quests, QuestView.COMPLETED, today), view == QuestView.COMPLETED) { view = QuestView.COMPLETED }
        }

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameText("Quest board", size = 40.sp, display = true)
                Spacer(Modifier.weight(1f))
                GameButton("+ New quest", { creating = true; selectedId = null }, background = GameColors.Sun)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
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
                        QuestRow(task, timetableTitles, now, selected = task.id == selectedId, tilt = TILTS[i % TILTS.size]) {
                            selectedId = task.id
                            creating = false
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    val selected = quests.firstOrNull { it.id == selectedId }
                    when {
                        creating -> NewQuestForm(
                            timetables = timetableTitles,
                            skillItems = skillItems,
                            onCreate = { ready -> selectedId = onCreate(ready); creating = false },
                            onCancel = { creating = false },
                        )
                        selected == null -> GameCard(Modifier.fillMaxWidth()) { GameText("Click a quest to see its details.", color = GameColors.Muted) }
                        else -> QuestDetails(selected, timetableTitles, now, onSave, { id -> onDelete(id); selectedId = null }, onOpenInTimer)
                    }
                }
            }
        }
    }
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