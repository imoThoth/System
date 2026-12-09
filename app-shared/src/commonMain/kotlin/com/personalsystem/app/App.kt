package com.personalsystem.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personalsystem.app.sync.SyncBadge
import com.personalsystem.app.sync.SyncPanel
import com.personalsystem.app.sync.SyncSettingsStore
import com.personalsystem.app.sync.SyncStore
import com.personalsystem.core.Levels
import com.personalsystem.core.Notifier
import com.personalsystem.core.Reminders
import com.personalsystem.core.XpRules
import com.personalsystem.data.CampaignRepository
import com.personalsystem.data.ProgressRepository
import com.personalsystem.data.SelfDevRepository
import com.personalsystem.data.SyncedDatabase
import com.personalsystem.feature.selfdev.SelfDevScreen
import com.personalsystem.feature.timer.QuestComplete
import com.personalsystem.feature.timer.TimerScreen
import com.personalsystem.feature.timetable.TimetableScreen
import com.personalsystem.feature.today.TodayScreen
import com.personalsystem.feature.todo.TodoScreen
import com.personalsystem.ui.AdaptiveRoot
import com.personalsystem.ui.GameBottomBar
import com.personalsystem.ui.GameTheme
import com.personalsystem.ui.GameTopBar
import com.personalsystem.ui.dottedPaper
import com.personalsystem.ui.isCompact
import kotlinx.coroutines.delay
import kotlin.coroutines.CoroutineContext

private val sections = listOf("Today", "To-do list", "Timetable", "Timer", "Self development")
private val shortSections = listOf("Today", "To-do", "Timetable", "Timer", "Self dev")
const val MOTTO = "You do not rise to the level of your goals, you fall to the level of your systems."

private const val FREE_TIMER = "free"

/**
 * The whole app, the same on desktop and Android. Each launcher passes in its own database, notifier,
 * sync settings store, and [io] (where database and network work runs);
 * the clock and time zone come from the device functions in DeviceTime.
 */
@Composable
fun App(db: SyncedDatabase, notifier: Notifier, syncSettings: SyncSettingsStore, io: CoroutineContext) {
    GameTheme { AdaptiveRoot {
        var selected by remember { mutableIntStateOf(0) }

        // Sync lives outside the key below, so it survives the reload it triggers.
        val syncStore = remember { SyncStore(db, syncSettings, io, ::deviceNow) }
        LaunchedEffect(Unit) { syncStore.syncNow() } // sync when the app opens (if set up)
        var syncOpen by remember { mutableStateOf(false) }

        // When a pull changes data, everything below is rebuilt from the database.
        key(syncStore.dataVersion) {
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
                    today = ::deviceToday,
                    onCompleted = { id, first ->
                        progressRepo.record(listOf(XpRules.campaignComplete(id, first)), deviceNow())
                        store.reloadProgress()
                    },
                    onArchived = { id, first ->
                        progressRepo.recordLoss(id, first, deviceNow())
                        store.reloadProgress()
                    },
                )
            }
            val timetableStore = remember { TimetableStore(progressRepo) { campaignStore.live + campaignStore.archived } }
            val timetableTitles = (campaignStore.live + campaignStore.archived).associate { it.id to it.title }
            val selfDevStore = remember {
                SelfDevStore(
                    port = SelfDevRepository(db),
                    recordXp = { events -> progressRepo.record(events, deviceNow()); store.reloadProgress() },
                    removeXp = { keys -> progressRepo.remove(keys); store.reloadProgress() },
                    today = ::deviceToday,
                    hourNow = { deviceHour(deviceNow()) },
                )
            }
            // Titles for quest links: campaigns and self development items.
            val linkTitles = timetableTitles + selfDevStore.items.associate { it.id to it.title }
            // The player: streak from any XP, badges, today's log.
            val playerStore = remember {
                PlayerStore(
                    progress = progressRepo,
                    notifier = notifier,
                    clock = ::deviceNow,
                    epochDayOf = ::deviceEpochDay,
                    startOfDay = ::deviceStartOfDay,
                )
            }
            LaunchedEffect(progress.xp) { playerStore.refresh() }

            // One clock for the whole app. Each tick also lets the store finish a quest that reached 0.
            var now by remember { mutableLongStateOf(deviceNow()) }
            LaunchedEffect(Unit) {
                while (true) {
                    now = deviceNow()
                    store.tick()
                    delay(250)
                }
            }
            // Habit reminders and a new day: checked every 30 seconds, each reminder shown once.
            val sentReminders = remember { mutableSetOf<String>() }
            LaunchedEffect(Unit) {
                while (true) {
                    val t = deviceNow()
                    Reminders.due(selfDevStore.items, selfDevStore.checkIns, deviceEpochDay(t), deviceHour(t), deviceMinute(t))
                        .filter { sentReminders.add(it.key) }
                        .forEach { notifier.notify(it.title, it.message) }
                    playerStore.refresh()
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
            val today = deviceEpochDay(now)

            Column(Modifier.fillMaxSize().dottedPaper().safeDrawingPadding()) {
                GameTopBar(
                    sections, selected, { selected = it },
                    streakDays = playerStore.streak,
                    level = Levels.level(progress.xp),
                    trailing = { SyncBadge(syncStore) { syncOpen = !syncOpen } },
                )
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val done = store.completion
                    if (done != null) {
                        QuestComplete(
                            completion = done,
                            progress = progress,
                            timetableTitles = linkTitles,
                            nextQuest = store.quests.firstOrNull { !it.isDone },
                            timeOfDay = ::deviceTimeOfDay,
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
                        0 -> TodayScreen(
                            motto = MOTTO,
                            xp = progress.xp,
                            streak = playerStore.streak,
                            todayXp = playerStore.todayXp,
                            earnedBadges = playerStore.badges,
                            running = store.running,
                            quests = store.quests,
                            campaigns = campaignStore.live,
                            statuses = timetableStore.statuses,
                            log = playerStore.todayLog,
                            titles = linkTitles + store.quests.associate { it.id to it.name },
                            now = now,
                            today = today,
                            timeOfDay = ::deviceTimeOfDay,
                            onOpenQuest = { id -> timerQuestId = id; selected = 3 },
                            onOpenTimetable = { selected = 2 },
                        )
                        1 -> TodoScreen(
                            quests = store.quests,
                            timetableTitles = linkTitles,
                            today = today,
                            now = now,
                            skillItems = selfDevStore.items.associate { it.id to it.title },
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
                            today = today,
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
                            timetableTitles = linkTitles,
                            now = now,
                            selectedQuestId = timerSelection,
                            onSelectQuest = { id -> timerQuestId = id ?: FREE_TIMER },
                            onStart = store::start,
                            onPause = store::pause,
                            onDeleteSession = store::deleteSession,
                            timeOfDay = ::deviceTimeOfDay,
                        )
                        else -> SelfDevScreen(
                            types = selfDevStore.types,
                            items = selfDevStore.items,
                            checkIns = selfDevStore.checkIns,
                            minutes = progress.selfDevelopmentMinutes,
                            today = today,
                            canCheckIn = selfDevStore::canCheckIn,
                            onCycleStep = selfDevStore::cycleStep,
                            onSaveRecord = selfDevStore::saveRecord,
                            onToggleCheckIn = selfDevStore::toggleCheckIn,
                            onCreateItem = selfDevStore::saveItem,
                            onCreateType = selfDevStore::createType,
                        )
                    }

                    // The sync panel drops down over the screen; a tap outside it closes it.
                    if (syncOpen) {
                        Box(
                            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { syncOpen = false },
                        ) {
                            SyncPanel(
                                syncStore,
                                now,
                                Modifier.align(Alignment.TopEnd).padding(12.dp)
                                    .then(if (isCompact) Modifier.fillMaxWidth() else Modifier.width(380.dp)),
                            )
                        }
                    }
                }
                if (isCompact) GameBottomBar(shortSections, selected, { selected = it })
            }
        } // key(syncStore.dataVersion)
    } }
}