package com.personalsystem.feature.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.FreeTimer
import com.personalsystem.core.Part
import com.personalsystem.core.Priority
import com.personalsystem.core.QuestDraft
import com.personalsystem.core.QuestDraft.LinkKind
import com.personalsystem.core.Repeat
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameSegmented
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled

/**
 * The New quest form. [timetables] and [skillItems] map ids to names for the link picker.
 * Nothing is created until the draft passes core's checks.
 */
@Composable
internal fun NewQuestForm(
    timetables: Map<String, String>,
    skillItems: Map<String, String>,
    onCreate: (QuestDraft.Result.Ready) -> Unit,
    onCancel: () -> Unit,
) {
    var draft by remember { mutableStateOf(QuestDraft(timetableId = timetables.keys.firstOrNull())) }
    var error by remember { mutableStateOf<String?>(null) }
    fun edit(change: (QuestDraft) -> QuestDraft) {
        draft = change(draft)
        error = null
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp)) {
        GameCard(Modifier.fillMaxWidth()) {
            GameText("New quest", size = 24.sp, display = true)

            Labeled("Name") {
                GameTextField(draft.name, { v -> edit { it.copy(name = v) } }, placeholder = "Write the GLOSSARY.md terms")
            }

            Labeled("Link to") {
                GameSegmented(listOf("Side quest", "Campaign", "Self development"), draft.linkKind.ordinal, { i ->
                    edit { it.copy(linkKind = LinkKind.entries[i]) }
                })
            }

            when (draft.linkKind) {
                LinkKind.SIDE_QUEST ->
                    GameText("A side quest stands on its own. It earns XP but adds no hours anywhere.", size = 13.sp, color = GameColors.Muted)

                LinkKind.TIMETABLE -> LinkBox {
                    Labeled("Campaign") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (timetables.isEmpty()) GameText("No campaigns shipped yet.", color = GameColors.Muted)
                            timetables.forEach { (id, title) ->
                                GameButton(title, { edit { it.copy(timetableId = id) } }, Modifier.fillMaxWidth(),
                                    background = if (draft.timetableId == id) GameColors.Sun else GameColors.White)
                            }
                        }
                    }
                    Labeled("Part") {
                        GameSegmented(listOf("Theory", "Practical", "Research"), draft.part?.ordinal ?: -1, { i ->
                            edit { it.copy(part = Part.entries[i]) }
                        })
                    }
                }

                LinkKind.SELF_DEVELOPMENT -> LinkBox {
                    if (skillItems.isEmpty()) {
                        GameText("No self development items yet. Add one on the Self development page, or link to a campaign.", color = GameColors.Muted)
                    }
                    skillItems.forEach { (id, itemName) ->
                        GameButton(itemName, { edit { it.copy(itemId = id) } }, Modifier.fillMaxWidth(),
                            background = if (draft.itemId == id) GameColors.Sun else GameColors.White)
                    }
                }
            }

            Labeled("Countdown in minutes · locked once created") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FreeTimer.QUICK_PICKS_MINUTES.forEach { m ->
                        GameButton("$m", { edit { it.copy(minutesText = "$m") } },
                            background = if (draft.minutesText.trim() == "$m") GameColors.Sun else GameColors.White)
                    }
                    GameTextField(draft.minutesText, { v -> edit { it.copy(minutesText = v) } }, Modifier.width(90.dp))
                }
            }

            Labeled("Due date (YYYY-MM-DD)") {
                GameTextField(draft.dueText, { v -> edit { it.copy(dueText = v) } }, placeholder = "No due date")
            }
            Labeled("Repeats") {
                GameSegmented(listOf("No", "Daily", "Weekdays", "Weekly"), draft.repeat.ordinal, { i -> edit { it.copy(repeat = Repeat.entries[i]) } })
            }
            Labeled("Priority") {
                GameSegmented(listOf("Low", "Medium", "High"), draft.priority.ordinal, { i -> edit { it.copy(priority = Priority.entries[i]) } })
            }
            Labeled("Notes") {
                GameTextField(draft.notes, { v -> edit { it.copy(notes = v) } }, singleLine = false, minLines = 2, placeholder = "Anything to remember")
            }

            error?.let { GameText(it, color = Color(0xFFB3261E)) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GameButton("Create quest", {
                    when (val result = draft.check()) {
                        is QuestDraft.Result.Ready -> onCreate(result)
                        is QuestDraft.Result.Problem -> error = result.message
                    }
                }, background = GameColors.Ink, contentColor = GameColors.White)
                GameButton("Cancel", onCancel)
                Spacer(Modifier.weight(1f))
                draft.minutes?.let { GameChip("Reward +$it XP${rewardTarget(draft)}", GameColors.Sun) }
            }
        }
    }
}

private fun rewardTarget(d: QuestDraft): String = when (d.linkKind) {
    LinkKind.SIDE_QUEST -> ""
    LinkKind.TIMETABLE -> d.part?.let { " to ${it.name.lowercase().replaceFirstChar(Char::uppercase)}" } ?: ""
    LinkKind.SELF_DEVELOPMENT -> " to self development"
}

@Composable
private fun LinkBox(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().background(Color(0xFFFFF9EC), shape).border(3.dp, GameColors.Ink, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}