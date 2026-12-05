package com.personalsystem.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Levels
import com.personalsystem.core.Progress
import com.personalsystem.feature.selfdev.SelfDevScreen
import com.personalsystem.feature.timer.TimerScreen
import com.personalsystem.feature.timetable.TimetableScreen
import com.personalsystem.feature.todo.TodoScreen
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameTheme
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTopBar
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.dottedPaper

private val sections = listOf("Today", "To-do list", "Timetable", "Timer", "Self development")

const val MOTTO = "You do not rise to the level of your goals, you fall to the level of your systems."

@Composable
fun App() {
    GameTheme {
        var selected by remember { mutableIntStateOf(0) }
        // Phase 0 keeps progress in memory. Phase 1 stores it in SQLite so it survives restarts.
        val store = remember { QuestStore.open() }
        val progress = store.progress
        Column(Modifier.fillMaxSize().dottedPaper()) {
            GameTopBar(sections, selected, { selected = it }, streakDays = 0, level = Levels.level(progress.xp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selected) {
                    0 -> TodayScreen(progress)
                    1 -> TodoScreen(
                        quests = store.quests,
                        timetableTitles = TimetableRegistry.all.associate { it.id to it.title },
                        today = java.time.LocalDate.now().toEpochDay(),
                        now = System.currentTimeMillis(),
                        // Temporary, until the form in step 4: adds a test quest so you can see the list work.
                        skillItems = emptyMap(), // the skill tree arrives in phase 3
                        onCreate = { r ->
                            store.create(r.name, r.link, r.minutes, r.dueEpochDay, r.priority, r.repeat, r.notes).id
                        },
                        onSave = store::updateDetails,
                        onDelete = store::delete,
                        onOpenInTimer = { selected = 3 },
                    )
                    2 -> TimetableScreen(TimetableRegistry.all, progress)
                    3 -> TimerScreen()
                    else -> SelfDevScreen()
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(progress: Progress) {
    Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        GameCard(Modifier.width(280.dp)) {
            GameChip("Level ${Levels.level(progress.xp)}", GameColors.Grape, GameColors.White)
            GameText("Learner", size = 20.sp)
            GameBar(Levels.progressInLevel(progress.xp), GameColors.Grape, height = 14.dp)
            GameText("${progress.xp} XP · ${Levels.xpToNextLevel(progress.xp)} to the next level", size = 13.sp, color = GameColors.Muted)
            GameText("1 minute finished = 1 XP", size = 12.sp, color = GameColors.Muted)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            GameText("Today", size = 44.sp, display = true)
            GameCard(Modifier.fillMaxWidth(), tilt = -0.6f) {
                GameText(MOTTO, size = 17.sp)
            }
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Sun, tilt = 0.4f) {
                SectionTitle("Campaigns")
                TimetableRegistry.all.forEach { t ->
                    GameText("${t.title} · ${t.weeks.size} stages · ${t.plannedHoursTotal} h", size = 15.sp)
                }
            }
            GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("Phase 0: the system is set up")
                GameText("This build has the app shell, the game look, the rules for tasks, the timer, XP and habits, and the CI/CD pipeline. Each phase adds one feature through a pull request and a tagged release.", color = GameColors.Muted)
            }
        }
    }
}
