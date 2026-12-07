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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Levels
import com.personalsystem.core.Progress
import com.personalsystem.core.Reminders
import com.personalsystem.core.Task
import com.personalsystem.core.Timetable
import com.personalsystem.core.XpRules
import com.personalsystem.data.CampaignRepository
import com.personalsystem.data.DesktopDatabase
import com.personalsystem.data.ProgressRepository
import com.personalsystem.data.SelfDevRepository
import com.personalsystem.feature.selfdev.SelfDevScreen
import com.personalsystem.feature.timer.QuestComplete
import com.personalsystem.feature.timer.TimerScreen
import com.personalsystem.feature.timetable.TimetableScreen
import com.personalsystem.feature.todo.TodoScreen
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTheme
import com.personalsystem.ui.GameTopBar
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.dottedPaper
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val sections = listOf("Today", "To-do list", "Timetable", "Timer", "Self development")

const val MOTTO = "You do not rise to the level of your goals, you fall to the level of your systems."

private const val FREE_TIMER = "free"
private val hhmm = DateTimeFormatter.ofPattern("HH:mm")
private fun timeOfDay(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(hhmm)

@Composable
fun App() {
    GameTheme {
        var selected by remember { mutableIntStateOf(0) }
        val db = remember { DesktopDatabase.open() }
        val store = remember { QuestStore.open(db) }
        val progress = store.progress

        // Campaigns come from every adapter: shipped modules plus the ones you make in the app.
        val progressRepo = remember { ProgressRepository(db) }
        val campaignRepo = remember { CampaignRepository(db) }
        val campaignStore = remember {
            CampaignStore(
                sources = TimetableRegistry.sources + campaignRepo,
                repo = campaignRepo,
                statusesOf = progressRepo::partStatuses,
                clearStatuses = progressRepo::clearPartStatuses,
                today = { LocalDate.now().toEpochDay() },
                onCompleted = { id, first ->
                    progressRepo.record(listOf(XpRules.campaignComplete(id, first)), System.currentTimeMillis())
                    store.reloadProgress()
                },
                onArchived = { id, first ->
                    progressRepo.recordLoss(id, first, System.currentTimeMillis())
                    store.reloadProgress()
                },
            )
        }
        val timetableStore = remember { TimetableStore(progressRepo) { campaignStore.live + campaignStore.archived } }
        val timetableTitles = (campaignStore.live + campaignStore.archived).associate { it.id to it.title }
        val selfDevStore = remember {
            SelfDevStore(
                port = SelfDevRepository(db),
                recordXp = { events -> progressRepo.record(events, System.currentTimeMillis()); store.reloadProgress() },
                removeXp = { keys -> progressRepo.remove(keys); store.reloadProgress() },
                today = { LocalDate.now().toEpochDay() },
                hourNow = { LocalTime.now().hour },
            )
        }
        // Titles for quest links: campaigns and self development items.
        val linkTitles = timetableTitles + selfDevStore.items.associate { it.id to it.title }
        // The player: streak from any XP, badges, today's log.
        val notifier = remember { DesktopNotifier() }
        val playerStore = remember {
            PlayerStore(
                progress = progressRepo,
                notifier = notifier,
                clock = System::currentTimeMillis,
                epochDayOf = { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() },
                startOfDay = { LocalDate.ofEpochDay(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() },
            )
        }
        LaunchedEffect(progress.xp) {
            playerStore.refresh()
            delay(60_000)
        }

        // One clock for the whole app. Each tick also lets the store finish a quest that reached 0.
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                store.tick()
                delay(250)
            }
        }
        // Habit reminders: checked every 30 seconds, each one shown once.
        val sentReminders = remember { mutableSetOf<String>() }
        LaunchedEffect(Unit) {
            while (true) {
                val t = LocalDateTime.now()
                Reminders.due(selfDevStore.items, selfDevStore.checkIns, t.toLocalDate().toEpochDay(), t.hour, t.minute)
                    .filter { sentReminders.add(it.key) }
                    .forEach { notifier.notify(it.title, it.message) }
                delay(30_000)
            }
        }

        // Which quest the Timer shows: one you picked, else the running one, else the first open one.
        var timerQuestId by remember { mutableStateOf<String?>(null) }
        val timerSelection = when (timerQuestId) {
            FREE_TIMER -> null
            null -> store.running?.id ?: store.quests.firstOrNull { !it.isDone }?.id
            else -> timerQuestId
        }

        Column(Modifier.fillMaxSize().dottedPaper()) {
            GameTopBar(sections, selected, { selected = it }, streakDays = playerStore.streak, level = Levels.level(progress.xp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val done = store.completion
                if (done != null) {
                    QuestComplete(
                        completion = done,
                        progress = progress,
                        timetableTitles = timetableTitles,
                        nextQuest = store.quests.firstOrNull { !it.isDone },
                        timeOfDay = ::timeOfDay,
                        onStartNext = { id ->
                            store.dismissCompletion()
                            timerQuestId = id
                            selected = 3
                            store.start(id)
                        },
                        onQuestBoard = { store.dismissCompletion(); selected = 1 },
                        onClose = store::dismissCompletion,
                    )
                } else when (selected) {
                    0 -> TodayScreen(progress, store.running, linkTitles, campaignStore.live, now) { id -> timerQuestId = id; selected = 3 }
                    1 -> TodoScreen(
                        quests = store.quests,
                        timetableTitles = timetableTitles,
                        today = LocalDate.now().toEpochDay(),
                        now = now,
                        skillItems = selfDevStore.items.associate { it.id to it.title }, // the skill tree arrives in phase 3
                        onCreate = { r ->
                            store.create(r.name, r.link, r.minutes, r.dueEpochDay, r.priority, r.repeat, r.notes).id
                        },
                        onSave = store::updateDetails,
                        onDelete = store::delete,
                        onOpenInTimer = { id -> timerQuestId = id; selected = 3 },
                    )
                    2 -> TimetableScreen(
                        timetables = campaignStore.live,
                        archived = campaignStore.archived,
                        progress = progress,
                        today = LocalDate.now().toEpochDay(),
                        statuses = timetableStore.statuses,
                        reviews = campaignStore.reviews,
                        onToggleReview = campaignStore::toggleReview,
                        onCycleStatus = { id, week, part ->
                            timetableStore.cycle(id, week, part)
                            campaignStore.refresh() // a finished campaign is recorded as completed
                        },
                        onCreateCampaign = { draft -> campaignStore.create(draft).also { timetableStore.reload() } },
                        canBringBack = campaignStore::canBringBack,
                        onBringBack = { id -> campaignStore.bringBack(id); timetableStore.reload() },
                    )
                    3 -> TimerScreen(
                        quests = store.quests,
                        timetableTitles = timetableTitles,
                        now = now,
                        selectedQuestId = timerSelection,
                        onSelectQuest = { id -> timerQuestId = id ?: FREE_TIMER },
                        onStart = store::start,
                        onPause = store::pause,
                        onDeleteSession = store::deleteSession,
                        timeOfDay = ::timeOfDay,
                    )
                    else -> SelfDevScreen(
                        types = selfDevStore.types,
                        items = selfDevStore.items,
                        checkIns = selfDevStore.checkIns,
                        minutes = progress.selfDevelopmentMinutes,
                        today = LocalDate.now().toEpochDay(),
                        canCheckIn = selfDevStore::canCheckIn,
                        onCycleStep = selfDevStore::cycleStep,
                        onSaveRecord = selfDevStore::saveRecord,
                        onToggleCheckIn = selfDevStore::toggleCheckIn,
                        onCreateItem = selfDevStore::saveItem,
                        onCreateType = selfDevStore::createType,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(
    progress: Progress,
    running: Task?,
    titles: Map<String, String>,
    campaigns: List<Timetable>,
    now: Long,
    onOpenTimer: (String) -> Unit,
) {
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
                campaigns.forEach { t ->
                    GameText("${t.title} · ${t.weeks.size} stages · ${t.plannedHoursTotal} h", size = 15.sp)
                }
            }
        }
    }
}