package com.personalsystem.feature.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Dates
import com.personalsystem.core.Priority
import com.personalsystem.core.Repeat
import com.personalsystem.core.Task
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameSegmented
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled

/**
 * One quest's details. Edits stay on screen until Save. The link and countdown are shown but can't be edited.
 * remember(task.id) resets the fields whenever a different quest is selected.
 */
@Composable
internal fun QuestDetails(
    task: Task,
    titles: Map<String, String>,
    now: Long,
    onSave: (Task) -> Unit,
    onDelete: (String) -> Unit,
    onOpenInTimer: (String) -> Unit,
) {
    var name by remember(task.id) { mutableStateOf(task.name) }
    var due by remember(task.id) { mutableStateOf(task.dueEpochDay?.let(Dates::iso) ?: "") }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var repeat by remember(task.id) { mutableStateOf(task.repeat) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var error by remember(task.id) { mutableStateOf<String?>(null) }
    var deleteArmed by remember(task.id) { mutableStateOf(false) }

    val link = describe(task.link, titles)
    val length = task.countdown.lengthMillis
    val remaining = task.countdown.remaining(now)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp)) {
        GameCard(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameChip(link.label, link.tint)
                GameChip("+${task.reward.minutes} XP", GameColors.Ink, GameColors.Sun)
            }
            GameText(task.name, size = 24.sp, display = true)

            // The countdown: shown, never editable.
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier.fillMaxWidth().background(GameColors.Tomato, shape).border(3.dp, GameColors.Ink, shape).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameText(if (task.isDone) "Done" else clock(remaining), size = 28.sp, display = true)
                    Spacer(Modifier.weight(1f))
                    GameText("of ${clock(length)} · fixed", size = 13.sp)
                }
                GameBar(1f - remaining.toFloat() / length, GameColors.Sun, height = 16.dp, track = Color(0xFF7A1F0C))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameText("${clock(length - remaining)} done · ${task.countdown.sessions.size} sessions", size = 13.sp)
                    Spacer(Modifier.weight(1f))
                    if (!task.isDone) GameButton("Open in timer", { onOpenInTimer(task.id) }, background = GameColors.Ink, contentColor = GameColors.White)
                }
            }

            Labeled("Name") { GameTextField(name, { name = it; error = null }) }
            Labeled("Due date (YYYY-MM-DD)") { GameTextField(due, { due = it; error = null }, placeholder = "No due date") }
            Labeled("Repeats") {
                GameSegmented(listOf("No", "Daily", "Weekdays", "Weekly"), repeat.ordinal, { repeat = Repeat.entries[it] })
            }
            Labeled("Priority") {
                GameSegmented(listOf("Low", "Medium", "High"), priority.ordinal, { priority = Priority.entries[it] })
            }
            Labeled("Notes") { GameTextField(notes, { notes = it }, singleLine = false, minLines = 3) }

            error?.let { GameText(it, color = Color(0xFFB3261E)) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Save", {
                    val dueDay = if (due.isBlank()) null else Dates.parseIso(due)
                    error = when {
                        name.isBlank() -> "Give the quest a name."
                        due.isNotBlank() && dueDay == null -> "Write the due date as YYYY-MM-DD, for example 2026-12-07."
                        else -> null
                    }
                    if (error == null) {
                        // copy() only touches the editable fields; link and countdown come along unchanged.
                        onSave(task.copy(name = name.trim(), dueEpochDay = dueDay, priority = priority, repeat = repeat, notes = notes))
                    }
                }, background = GameColors.Ink, contentColor = GameColors.White)
                GameButton(
                    if (deleteArmed) "Press again to delete" else "Delete",
                    { if (deleteArmed) onDelete(task.id) else deleteArmed = true },
                    background = if (deleteArmed) GameColors.Tomato else GameColors.White,
                )
            }
            GameText("The link and countdown are locked in when the quest is created.", size = 12.sp, color = GameColors.Muted)
        }
    }
}