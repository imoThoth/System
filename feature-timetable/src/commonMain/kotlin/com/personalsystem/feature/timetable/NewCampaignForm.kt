package com.personalsystem.feature.timetable

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignRules
import com.personalsystem.core.CampaignTemplate
import com.personalsystem.core.Dates
import com.personalsystem.core.Part
import com.personalsystem.core.WeekPlan
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled

/**
 * Everything up front: title, subtitle, start date, and hours plus notes for each of the 5 fixed weeks.
 * [onStart] returns the problems; an empty list means it was saved.
 */
@Composable
fun NewCampaignForm(
    today: Long,
    onStart: (CampaignDraft) -> List<String>,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var startText by remember { mutableStateOf(Dates.iso(today)) }
    val hours = remember { mutableStateListOf(*Array(CampaignRules.WEEKS * 3) { "" }) } // week * 3 + part
    val notes = remember { mutableStateListOf(*Array(CampaignRules.WEEKS) { "" }) }
    var problems by remember { mutableStateOf(emptyList<String>()) }

    val start = Dates.parseIso(startText.trim())
    val badHours = hours.any { it.isNotBlank() && it.trim().toIntOrNull() == null }
    val draft = CampaignDraft(
        title = title,
        subtitle = subtitle,
        startDay = start ?: today,
        weeks = List(CampaignRules.WEEKS) { w ->
            WeekPlan(Part.entries.associateWith { p -> hours[w * 3 + p.ordinal].trim().toIntOrNull() ?: 0 }, notes[w])
        },
    )
    val total = draft.weeks.sumOf { it.hours.values.sum() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GameCard(Modifier.fillMaxWidth(), background = GameColors.Cobalt) {
            GameChip("New campaign", GameColors.Sun)
            GameText(title.ifBlank { "Name your campaign" }, size = 30.sp, color = GameColors.White, display = true)
            GameText(
                if (start == null) "5 weeks · $total h planned"
                else "5 weeks · $total h planned · last day ${Dates.short(CampaignRules.deadline(start) - 1)}",
                color = Color(0xFFDCE4FF),
            )
            GameText("Miss the last day and the campaign is archived and its XP is lost.", size = 12.sp, color = Color(0xFFDCE4FF))
        }

        GameCard(Modifier.fillMaxWidth()) {
            Labeled("Title") { GameTextField(title, { title = it }, modifier = Modifier.fillMaxWidth()) }
            Labeled("Subtitle") { GameTextField(subtitle, { subtitle = it }, modifier = Modifier.fillMaxWidth()) }
            Labeled("Start date (YYYY-MM-DD)") { GameTextField(startText, { startText = it }, modifier = Modifier.width(200.dp)) }
        }

        CampaignTemplate.stages.forEachIndexed { w, stage ->
            GameCard(Modifier.fillMaxWidth(), tilt = if (w % 2 == 0) -0.3f else 0.3f) {
                GameChip(
                    if (start == null) "Week ${w + 1}" else "Week ${w + 1} · ${Dates.short(start + w * 7L)}",
                    GameColors.Sun,
                )
                GameText(stage.title, size = 22.sp, display = true)
                GameText(stage.context, color = GameColors.Muted)
                if (w == 3) GameText("Review checkpoints: after ${CampaignTemplate.reviewDays.joinToString(", ")} days", size = 12.sp, color = GameColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Part.entries.forEach { p ->
                        Labeled("${p.name.lowercase().replaceFirstChar(Char::uppercase)} h") {
                            GameTextField(hours[w * 3 + p.ordinal], { hours[w * 3 + p.ordinal] = it }, modifier = Modifier.width(110.dp))
                        }
                    }
                }
                Labeled("Your notes") { GameTextField(notes[w], { notes[w] = it }, modifier = Modifier.fillMaxWidth()) }
            }
        }

        if (problems.isNotEmpty()) {
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Tomato) {
                problems.forEach { GameText(it, color = GameColors.White, weight = FontWeight.Black) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton("Start campaign", {
                val local = buildList {
                    if (start == null) add("The start date must look like 2026-12-07.")
                    if (badHours) add("Hours must be whole numbers.")
                }
                problems = local.ifEmpty { onStart(draft) }
            }, background = GameColors.Mint, tilt = -1f)
            GameButton("Cancel", onCancel)
        }
    }
}