package com.personalsystem.feature.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Completion
import com.personalsystem.core.Levels
import com.personalsystem.core.Progress
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText

/** The victory screen shown when a quest's countdown reaches 0. */
@Composable
fun QuestComplete(
    completion: Completion,
    progress: Progress,
    timetableTitles: Map<String, String>,
    nextQuest: Task?,
    timeOfDay: (Long) -> String,
    onStartNext: (String) -> Unit,
    onQuestBoard: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val task = completion.task
    val minutes = completion.reward.minutes
    val length = clock(task.countdown.lengthMillis)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GameCard(Modifier.fillMaxWidth(), background = GameColors.Sun) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameChip("Quest complete", GameColors.Ink, GameColors.White)
                GameText(linkLabel(task.link, timetableTitles), size = 14.sp, weight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(120.dp).rotate(8f).background(GameColors.Tomato, CircleShape).border(3.dp, GameColors.Ink, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { GameText("+$minutes XP", size = 24.sp, color = GameColors.White, display = true) }
            }
            GameText(task.name, size = 40.sp, display = true)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                GameText("0:00", size = 96.sp, display = true)
                GameText(
                    "$length of $length, beaten at ${task.countdown.finishedAt?.let(timeOfDay) ?: "now"}",
                    size = 16.sp, weight = FontWeight.Black, modifier = Modifier.padding(bottom = 14.dp),
                )
            }
            GameBar(1f, GameColors.Tomato, height = 22.dp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            GameCard(Modifier.weight(1f), tilt = -0.5f) {
                GameText("Loot", size = 16.sp, display = true)
                GameText(lootLine(task.link, minutes, timetableTitles), size = 18.sp, weight = FontWeight.Black)
                lootTotal(task.link, progress)?.let { GameText(it, size = 14.sp) }
            }
            if (completion.leveledUp) {
                GameCard(Modifier.weight(1f), background = GameColors.Grape, tilt = 0.6f) {
                    GameText("Level up!", size = 16.sp, color = GameColors.White, display = true)
                    GameText("Lv ${completion.levelBefore} → Lv ${completion.levelAfter}", size = 30.sp, color = GameColors.White, display = true)
                    GameBar(Levels.progressInLevel(completion.xpAfter), GameColors.Sun, height = 14.dp, track = GameColors.White)
                    GameText("${completion.xpBefore} + $minutes = ${completion.xpAfter} XP", size = 14.sp, color = GameColors.White)
                }
            } else {
                GameCard(Modifier.weight(1f), tilt = 0.6f) {
                    GameText("XP", size = 16.sp, display = true)
                    GameText("${completion.xpBefore} → ${completion.xpAfter} XP", size = 22.sp, weight = FontWeight.Black)
                    GameBar(Levels.progressInLevel(completion.xpAfter), GameColors.Grape, height = 14.dp)
                    GameText("${Levels.xpToNextLevel(completion.xpAfter)} XP to Lv ${completion.levelAfter + 1}", size = 13.sp, color = GameColors.Muted)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            nextQuest?.let { GameButton("Next quest: ${it.name}", { onStartNext(it.id) }, background = GameColors.Ink, contentColor = GameColors.White) }
            GameButton("Quest board", onQuestBoard)
            GameButton("Close", onClose)
        }
    }
}

private fun lootLine(link: TaskLink, minutes: Long, titles: Map<String, String>): String = when (link) {
    TaskLink.Standalone -> "+$minutes XP from a side quest"
    is TaskLink.SelfDevelopment -> "+$minutes min to ${titles[link.itemId] ?: "self development"}"
    is TaskLink.Timetable -> "+$minutes min to ${titles[link.timetableId] ?: link.timetableId}'s ${link.part.name.lowercase()}"
}

private fun lootTotal(link: TaskLink, progress: Progress): String? = when (link) {
    is TaskLink.Timetable -> {
        val total = progress.minutesFor(link.timetableId, link.part)
        "${link.part.name.lowercase().replaceFirstChar(Char::uppercase)} total: ${total / 60} h ${total % 60} min"
    }
    else -> null
}