package com.personalsystem.feature.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Part
import com.personalsystem.core.Progress
import com.personalsystem.core.Timetable
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.SectionTitle

private val partNames = mapOf(Part.THEORY to "Theory", Part.PRACTICAL to "Practical", Part.RESEARCH to "Research")

/** Timetables shown as campaigns: a list on the left, the selected campaign on the right. */
@Composable
fun TimetableScreen(timetables: List<Timetable>, progress: Progress, modifier: Modifier = Modifier) {
    var selectedId by remember { mutableStateOf(timetables.firstOrNull()?.id) }
    val selected = timetables.firstOrNull { it.id == selectedId }

    Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        GameCard(Modifier.width(280.dp)) {
            SectionTitle("Campaigns")
            if (timetables.isEmpty()) GameText("No campaigns shipped yet.", color = GameColors.Muted)
            timetables.forEach { t ->
                val doneHours = Part.entries.sumOf { progress.minutesFor(t.id, it) } / 60f
                val on = t.id == selectedId
                Column(
                    Modifier.fillMaxWidth().background(if (on) Color(0xFFE4EAFF) else GameColors.White, RoundedCornerShape(12.dp))
                        .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp)).clickable { selectedId = t.id }.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GameText(t.title, size = 15.sp, weight = FontWeight.Black)
                    GameBar(doneHours / t.plannedHoursTotal, GameColors.Cobalt, height = 10.dp, track = GameColors.White)
                    GameText("${t.weeks.size} stages · ${doneHours.toInt()} / ${t.plannedHoursTotal} h", size = 12.sp, color = GameColors.Muted)
                }
            }
        }

        if (selected != null) Campaign(selected, progress, Modifier.weight(1f))
    }
}

@Composable
private fun Campaign(t: Timetable, progress: Progress, modifier: Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GameCard(Modifier.fillMaxWidth(), background = GameColors.Cobalt) {
            GameChip("Campaign", GameColors.Sun)
            GameText(t.title, size = 30.sp, color = GameColors.White, display = true)
            GameText(t.subtitle, color = Color(0xFFDCE4FF))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Part.entries.forEachIndexed { i, part ->
                    val done = progress.minutesFor(t.id, part) / 60
                    val bg = listOf(GameColors.White, GameColors.Sun, GameColors.Mint)[i]
                    GameCard(background = bg, tilt = listOf(-2f, 1.5f, -1f)[i]) {
                        GameText("$done/${t.plannedHours(part)}", size = 20.sp, display = true)
                        GameText("${partNames[part]!!.lowercase()} h", size = 12.sp)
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
            GameCard(Modifier.fillMaxWidth(), tilt = if (i % 2 == 0) -0.3f else 0.3f) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameChip("Stage ${i + 1} · ${w.start}", GameColors.Sun)
                    t.phases.firstOrNull { it.key == w.phaseKey }?.let { GameChip(it.name, Color(it.colorHex), GameColors.White) }
                }
                GameText(w.title, size = 22.sp, display = true)
                GameText(w.context, color = GameColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Part.entries.forEach { part ->
                        GameChip("${partNames[part]} · ${w.hours[part] ?: 0} h · +${(w.hours[part] ?: 0) * 60} XP", GameColors.White)
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

