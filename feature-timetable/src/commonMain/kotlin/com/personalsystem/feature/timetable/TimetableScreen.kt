package com.personalsystem.feature.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Part
import com.personalsystem.core.CampaignHours
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Progress
import com.personalsystem.core.Timetable
import com.personalsystem.core.isWeekDone
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.SectionTitle

/**
 * Timetables shown as campaigns. [statuses] is timetable id → week index → part → status;
 * a missing entry means To do. [onCycleStatus] is called when a status button is pressed.
 */
@Composable
fun TimetableScreen(
    timetables: List<Timetable>,
    progress: Progress,
    statuses: Map<String, Map<Int, Map<Part, PartStatus>>>,
    onCycleStatus: (timetableId: String, weekIndex: Int, part: Part) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember { mutableStateOf(timetables.firstOrNull()?.id) }
    val selected = timetables.firstOrNull { it.id == selectedId }

    Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        GameCard(Modifier.width(280.dp)) {
            SectionTitle("Campaigns")
            if (timetables.isEmpty()) GameText("No campaigns shipped yet.", color = GameColors.Muted)
            timetables.forEach { t ->
                val doneMinutes = CampaignHours.totalMinutes(t, statuses[t.id].orEmpty()) { progress.minutesFor(t.id, it) }
                val doneHours = doneMinutes / 60f
                val on = t.id == selectedId
                Column(
                    Modifier.fillMaxWidth().background(if (on) Color(0xFFE4EAFF) else GameColors.White, RoundedCornerShape(12.dp))
                        .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp)).clickable { selectedId = t.id }.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GameText(t.title, size = 15.sp, weight = FontWeight.Black)
                    GameBar(doneHours / t.plannedHoursTotal, GameColors.Cobalt, height = 10.dp, track = GameColors.White)
                    GameText("${t.weeks.size} stages · ${hoursText(doneMinutes)} / ${t.plannedHoursTotal} h", size = 12.sp, color = GameColors.Muted)
                }
            }
        }

        if (selected != null) {
            Campaign(selected, progress, statuses[selected.id].orEmpty(), { week, part -> onCycleStatus(selected.id, week, part) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Campaign(
    t: Timetable,
    progress: Progress,
    statuses: Map<Int, Map<Part, PartStatus>>,
    onCycle: (weekIndex: Int, part: Part) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GameCard(Modifier.fillMaxWidth(), background = GameColors.Cobalt) {
            GameChip("Campaign", GameColors.Sun)
            GameText(t.title, size = 30.sp, color = GameColors.White, display = true)
            GameText(t.subtitle, color = Color(0xFFDCE4FF))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

        GameCard(Modifier.fillMaxWidth(), background = Color(0xFFFFF9EC)) {
            SectionTitle("Map")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                t.weeks.forEachIndexed { i, w ->
                    val color = t.phases.firstOrNull { it.key == w.phaseKey }?.let { Color(it.colorHex) } ?: GameColors.Cobalt
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier.size(42.dp).background(color, CircleShape).border(3.dp, GameColors.Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { GameText("${i + 1}", size = 15.sp, color = GameColors.White, display = true) }
                        GameText(w.start.substring(5), size = 11.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                t.phases.forEach { GameChip(it.name, GameColors.White) }
            }
        }

        GameText("Stages", size = 22.sp, display = true)
        t.weeks.forEachIndexed { i, w ->
            val weekStatuses = statuses[i].orEmpty()
            GameCard(Modifier.fillMaxWidth(), tilt = if (i % 2 == 0) -0.3f else 0.3f) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameChip("Stage ${i + 1} · ${w.start}", GameColors.Sun)
                    t.phases.firstOrNull { it.key == w.phaseKey }?.let { GameChip(it.name, Color(it.colorHex), GameColors.White) }
                    if (isWeekDone(weekStatuses)) GameChip("Stage cleared!", GameColors.Mint)
                }
                GameText(w.title, size = 22.sp, display = true)
                GameText(w.context, color = GameColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Part.entries.forEach { part ->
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