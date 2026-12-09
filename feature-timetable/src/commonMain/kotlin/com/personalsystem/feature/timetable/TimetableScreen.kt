@file:OptIn(ExperimentalLayoutApi::class)

package com.personalsystem.feature.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignHours
import com.personalsystem.core.CampaignMap
import com.personalsystem.core.CampaignRules
import com.personalsystem.core.CampaignTemplate
import com.personalsystem.core.Dates
import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Progress
import com.personalsystem.core.Timetable
import com.personalsystem.core.isWeekDone
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.ListDetail
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.isCompact
import kotlinx.coroutines.launch

/**
 * Timetables shown as campaigns. [statuses] is timetable id → week index → part → status;
 * a missing entry means To do. [onCycleStatus] is called when a status button is pressed.
 * [onCreateCampaign] saves a new campaign and returns its problems (empty when saved).
 * [archived] campaigns missed their deadline; [onBringBack] restarts one when [canBringBack] allows it.
 * [reviews] is campaign id → the week 4 review checkpoints ticked, by days.
 * Laptop: the list and the campaign side by side. Phone: the list, then a campaign full screen.
 */
@Composable
fun TimetableScreen(
    timetables: List<Timetable>,
    archived: List<Timetable>,
    progress: Progress,
    today: Long,
    statuses: Map<String, Map<Int, Map<Part, PartStatus>>>,
    reviews: Map<String, Set<Int>>,
    onCycleStatus: (timetableId: String, weekIndex: Int, part: Part) -> Unit,
    onToggleReview: (timetableId: String, afterDays: Int) -> Unit,
    onCreateCampaign: (CampaignDraft) -> List<String>,
    canBringBack: (String) -> Boolean,
    onBringBack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember { mutableStateOf(timetables.firstOrNull()?.id) }
    var creating by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(false) } // on a phone: a campaign is open full screen
    val selected = timetables.firstOrNull { it.id == selectedId } ?: timetables.firstOrNull()

    ListDetail(
        showDetail = creating || (picked && selected != null),
        onBack = { creating = false; picked = false },
        modifier = modifier,
        listWidth = 280.dp,
        list = { m ->
            Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                GameCard(Modifier.fillMaxWidth()) {
                    SectionTitle("Campaigns")
                    if (timetables.isEmpty()) GameText("No campaigns yet.", color = GameColors.Muted)
                    timetables.forEach { t ->
                        val doneMinutes = CampaignHours.totalMinutes(t, statuses[t.id].orEmpty()) { progress.minutesFor(t.id, it) }
                        val doneHours = doneMinutes / 60f
                        val on = !creating && t.id == selected?.id
                        Column(
                            Modifier.fillMaxWidth().background(if (on) Color(0xFFE4EAFF) else GameColors.White, RoundedCornerShape(12.dp))
                                .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp))
                                .clickable { selectedId = t.id; creating = false; picked = true }.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GameText(t.title, size = 15.sp, weight = FontWeight.Black)
                            GameBar(doneHours / t.plannedHoursTotal, GameColors.Cobalt, height = 10.dp, track = GameColors.White)
                            GameText("${t.weeks.size} stages · ${hoursText(doneMinutes)} / ${t.plannedHoursTotal} h", size = 12.sp, color = GameColors.Muted)
                        }
                    }
                    GameButton("+ New campaign", { creating = true }, Modifier.fillMaxWidth(), background = GameColors.Sun, tilt = -1f)
                }

                if (archived.isNotEmpty()) {
                    GameCard(Modifier.fillMaxWidth(), background = GameColors.Track) {
                        SectionTitle("Archived")
                        archived.forEach { t ->
                            Column(
                                Modifier.fillMaxWidth().background(GameColors.White, RoundedCornerShape(12.dp))
                                    .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                GameText(t.title, size = 15.sp, weight = FontWeight.Black, color = GameColors.Muted)
                                GameText("Missed the deadline", size = 12.sp, color = GameColors.Muted)
                                if (canBringBack(t.id)) GameButton("Bring back", { onBringBack(t.id) }, background = GameColors.Mint)
                                else GameChip("Complete a campaign to unlock", GameColors.Track)
                            }
                        }
                    }
                }
            }
        },
        detail = { m ->
            when {
                creating -> NewCampaignForm(
                    today = today,
                    onStart = { draft -> onCreateCampaign(draft).also { if (it.isEmpty()) creating = false } },
                    onCancel = { creating = false },
                    modifier = m,
                )
                selected != null -> Campaign(
                    t = selected,
                    progress = progress,
                    today = today,
                    statuses = statuses[selected.id].orEmpty(),
                    reviewsDone = reviews[selected.id].orEmpty(),
                    onCycle = { week, part -> onCycleStatus(selected.id, week, part) },
                    onToggleReview = { days -> onToggleReview(selected.id, days) },
                    modifier = m,
                )
                else -> GameCard(m) { GameText("Pick a campaign, or press + New campaign.", color = GameColors.Muted) }
            }
        },
    )
}

@Composable
private fun Campaign(
    t: Timetable,
    progress: Progress,
    today: Long,
    statuses: Map<Int, Map<Part, PartStatus>>,
    reviewsDone: Set<Int>,
    onCycle: (weekIndex: Int, part: Part) -> Unit,
    onToggleReview: (afterDays: Int) -> Unit,
    modifier: Modifier,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val stageY = remember(t.id) { mutableStateMapOf<Int, Float>() }
    var partFilter by remember(t.id) { mutableStateOf<Part?>(null) }
    var phaseFilter by remember(t.id) { mutableStateOf<String?>(null) }
    val visible = CampaignMap.visibleStages(t, phaseFilter)
    val compact = isCompact

    Column(modifier.fillMaxSize().verticalScroll(scroll).padding(end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GameCard(Modifier.fillMaxWidth(), background = GameColors.Cobalt) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GameChip("Campaign", GameColors.Sun)
                val deadline = CampaignRules.deadline(t)
                when {
                    CampaignRules.isComplete(t, statuses) -> GameChip("Campaign complete!", GameColors.Mint)
                    deadline != null && today < deadline -> GameChip("${deadline - today} days left", GameColors.Tomato)
                }
            }
            GameText(t.title, size = if (compact) 24.sp else 30.sp, color = GameColors.White, display = true)
            GameText(t.subtitle, color = Color(0xFFDCE4FF))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Part.entries.forEachIndexed { i, part ->
                    val done = hoursText(CampaignHours.partMinutes(t, part, statuses, progress.minutesFor(t.id, part)))
                    val bg = listOf(GameColors.White, GameColors.Sun, GameColors.Mint)[i]
                    GameCard(background = bg, tilt = listOf(-2f, 1.5f, -1f)[i]) {
                        GameText("$done/${t.plannedHours(part)}", size = 20.sp, display = true)
                        GameText("${part.label.lowercase()} h", size = 12.sp)
                    }
                }
            }
        }

        StageMap(t, today, statuses) { i ->
            scope.launch {
                if (i !in visible) {
                    // The stage is hidden by the phase filter: show everything, then wait for the layout before scrolling.
                    phaseFilter = null
                    withFrameNanos { }
                    withFrameNanos { }
                }
                stageY[i]?.let { scroll.animateScrollTo(it.toInt()) }
            }
        }

        GameText("Stages", size = 22.sp, display = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterButton("All parts", partFilter == null) { partFilter = null }
            Part.entries.forEach { part -> FilterButton(part.label, partFilter == part) { partFilter = part } }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterButton("All phases", phaseFilter == null) { phaseFilter = null }
            t.phases.forEach { phase -> FilterButton(phase.name, phaseFilter == phase.key) { phaseFilter = phase.key } }
        }

        visible.forEach { i ->
            val w = t.weeks[i]
            val weekStatuses = statuses[i].orEmpty()
            GameCard(
                Modifier.fillMaxWidth().onGloballyPositioned { stageY[i] = it.positionInParent().y },
                tilt = if (i % 2 == 0) -0.3f else 0.3f,
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameChip("Stage ${i + 1} · ${w.start}", GameColors.Sun)
                    t.phases.firstOrNull { it.key == w.phaseKey }?.let { GameChip(it.name, Color(it.colorHex), GameColors.White) }
                    if (CampaignMap.currentWeek(t, today) == i) GameChip("This week", GameColors.Tomato)
                    if (isWeekDone(weekStatuses)) GameChip("Stage cleared!", GameColors.Mint)
                }
                GameText(w.title, size = 22.sp, display = true)
                GameText(w.context, color = GameColors.Muted)
                if (i == 3 && t.weeks.size == CampaignRules.WEEKS) {
                    CampaignTemplate.reviews.forEach { r ->
                        ReviewCheck(r, r.afterDays in reviewsDone) { onToggleReview(r.afterDays) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
                    Part.entries.filter { partFilter == null || it == partFilter }.forEach { part ->
                        StatusButton(
                            part = part,
                            hours = w.hours[part] ?: 0,
                            status = weekStatuses[part] ?: PartStatus.TODO,
                            modifier = Modifier.weight(1f),
                        ) { onCycle(i, part) }
                    }
                }
            }
        }
    }
}

/** One week 4 review checkpoint: a tick box and what to review. */
@Composable
private fun ReviewCheck(review: CampaignTemplate.Review, done: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clickable(role = Role.Checkbox, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(24.dp).background(if (done) GameColors.Leaf else GameColors.White, RoundedCornerShape(6.dp))
                .border(2.dp, GameColors.Ink, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) { if (done) GameText("✓", color = GameColors.White, weight = FontWeight.Black) }
        GameText("After ${review.afterDays} days: ${review.what}", weight = if (done) FontWeight.Normal else FontWeight.Bold)
    }
}

/** The route: one stop per stage, with a bar per part, a filled circle when cleared, and YOU on this week. */
@Composable
private fun StageMap(t: Timetable, today: Long, statuses: Map<Int, Map<Part, PartStatus>>, onStop: (Int) -> Unit) {
    val current = CampaignMap.currentWeek(t, today)
    GameCard(Modifier.fillMaxWidth(), background = Color(0xFFFFF9EC)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Map")
            val first = CampaignMap.firstDay(t)
            when {
                current != null -> GameChip("Stage ${current + 1} this week", GameColors.Tomato)
                first != null && today < first -> GameChip("Starts ${Dates.short(first)}", GameColors.Sun)
                else -> GameChip("Campaign over", GameColors.Mint)
            }
        }
        val ink = GameColors.Ink
        Row(
            Modifier.fillMaxWidth().drawBehind {
                // A dashed path through the middle of the circles: 22.dp for the YOU slot, plus half a 44.dp circle.
                val y = 44.dp.toPx()
                val inset = 24.dp.toPx()
                drawLine(ink, Offset(inset, y), Offset(size.width - inset, y), strokeWidth = 4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            },
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            t.weeks.forEachIndexed { i, w ->
                val phase = t.phases.firstOrNull { it.key == w.phaseKey }?.let { Color(it.colorHex) } ?: GameColors.Cobalt
                val weekStatuses = statuses[i].orEmpty()
                val cleared = isWeekDone(weekStatuses)
                Column(
                    Modifier.width(48.dp).clickable(role = Role.Button) { onStop(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        if (i == current) GameChip("YOU", GameColors.Tomato)
                    }
                    Box(
                        Modifier.size(44.dp).background(if (cleared) phase else GameColors.White, CircleShape).border(3.dp, if (cleared) GameColors.Ink else phase, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { GameText("${i + 1}", size = 15.sp, color = if (cleared) GameColors.White else phase, display = true) }
                    Row(Modifier.width(36.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Part.entries.forEach { part ->
                            val done = weekStatuses[part] == PartStatus.DONE
                            Box(Modifier.weight(1f).height(6.dp).background(if (done) part.color else GameColors.White, RoundedCornerShape(2.dp)).border(1.5.dp, GameColors.Ink, RoundedCornerShape(2.dp)))
                        }
                    }
                    GameText(w.start.substring(5), size = 11.sp)
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            t.phases.forEach { GameChip(it.name, GameColors.White) }
        }
    }
}

/** One part's button: its colour along the top, the hours and XP, and the status. Press to move it on. */
@Composable
private fun StatusButton(part: Part, hours: Int, status: PartStatus, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val done = status == PartStatus.DONE
    val background = when (status) {
        PartStatus.TODO -> GameColors.White
        PartStatus.IN_PROGRESS -> part.tint
        PartStatus.DONE -> part.color
    }
    val text = if (done) GameColors.White else GameColors.Ink
    Column(
        modifier
            .background(background, shape)
            .border(3.dp, GameColors.Ink, shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(8.dp).background(part.color))
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GameText(part.label, weight = FontWeight.Black, color = text)
            GameText("$hours h · +${hours * 60} XP", size = 12.sp, color = text)
            GameChip(status.label, if (done) GameColors.White else GameColors.Track)
        }
    }
}

/** A filter button: dark when picked, white otherwise. */
@Composable
private fun FilterButton(label: String, on: Boolean, onClick: () -> Unit) {
    GameButton(
        label, onClick,
        background = if (on) GameColors.Ink else GameColors.White,
        contentColor = if (on) GameColors.White else GameColors.Ink,
    )
}

private val Part.label get() = name.lowercase().replaceFirstChar(Char::uppercase)

private val Part.color get() = when (this) {
    Part.THEORY -> GameColors.Cobalt
    Part.PRACTICAL -> GameColors.Tomato
    Part.RESEARCH -> GameColors.Leaf
}

private val Part.tint get() = when (this) {
    Part.THEORY -> Color(0xFFE4EAFF)
    Part.PRACTICAL -> Color(0xFFFFE1D9)
    Part.RESEARCH -> Color(0xFFDDF2E3)
}

private val PartStatus.label get() = when (this) {
    PartStatus.TODO -> "To do"
    PartStatus.IN_PROGRESS -> "In progress"
    PartStatus.DONE -> "Done"
}

/** 600 → "10", 45 → "0.7": whole hours when exact, otherwise one decimal. */
private fun hoursText(minutes: Long): String =
    if (minutes % 60 == 0L) "${minutes / 60}" else "${minutes / 6 / 10.0}"