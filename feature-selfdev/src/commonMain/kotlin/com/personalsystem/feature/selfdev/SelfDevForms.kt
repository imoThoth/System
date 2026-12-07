package com.personalsystem.feature.selfdev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.FieldSpec
import com.personalsystem.core.Frequency
import com.personalsystem.core.ItemType
import com.personalsystem.core.Measure
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.Step
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameSegmented
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled
import com.personalsystem.ui.SectionTitle

/** A new item of any type. [onSave] returns the problems; an empty list means it was saved. */
@Composable
fun NewItemForm(
    types: List<ItemType>,
    onSave: (SelfDevItem) -> List<String>,
    onNewType: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var typeIndex by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    val fields = remember { mutableStateMapOf<String, String>() }
    val steps = remember { mutableStateListOf("") }
    var hourly by remember { mutableStateOf(false) }
    var fromText by remember { mutableStateOf("9") }
    var untilText by remember { mutableStateOf("17") }
    var targetHours by remember { mutableStateOf("") }
    var problems by remember { mutableStateOf(emptyList<String>()) }
    val type = types.getOrNull(typeIndex) ?: return
    val color = Color(type.colorHex)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GameCard(Modifier.fillMaxWidth(), background = color) {
            GameChip("New ${type.name.lowercase()} item", GameColors.Sun)
            GameText(title.ifBlank { "Name it" }, size = 30.sp, color = GameColors.White, display = true)
        }

        GameCard(Modifier.fillMaxWidth()) {
            Labeled("Type") {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEachIndexed { i, t ->
                        val on = i == typeIndex
                        GameButton(
                            t.name, { typeIndex = i; problems = emptyList() },
                            background = if (on) Color(t.colorHex) else GameColors.White,
                            contentColor = if (on) GameColors.White else GameColors.Ink,
                        )
                    }
                }
            }
            GameButton("+ New type", onNewType)
            Labeled("Title") { GameTextField(title, { title = it }, modifier = Modifier.fillMaxWidth()) }
            type.fields.forEach { f ->
                Labeled(f.label) { GameTextField(fields[f.key] ?: "", { fields[f.key] = it }, modifier = Modifier.fillMaxWidth()) }
            }
        }

        when (type.measure) {
            Measure.STEPS -> GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("${type.stepName}s")
                steps.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameText("${i + 1}", weight = FontWeight.Black)
                        GameTextField(s, { steps[i] = it }, modifier = Modifier.weight(1f))
                        if (steps.size > 1) GameButton("×", { steps.removeAt(i) })
                    }
                }
                GameButton("+ Add ${type.stepName.lowercase()}", { steps.add("") })
            }
            Measure.CHECK_INS -> GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("How often")
                GameSegmented(listOf("Every day", "Every hour"), if (hourly) 1 else 0, { hourly = it == 1 })
                if (hourly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Labeled("First hour (0–23)") { GameTextField(fromText, { fromText = it }, modifier = Modifier.width(140.dp)) }
                        Labeled("Last hour (0–23)") { GameTextField(untilText, { untilText = it }, modifier = Modifier.width(140.dp)) }
                    }
                    GameText("Every hour from the first to the last must be checked in for the day to count.", size = 12.sp, color = GameColors.Muted)
                }
            }
            Measure.MINUTES -> GameCard(Modifier.fillMaxWidth()) {
                Labeled("Target (hours)") { GameTextField(targetHours, { targetHours = it }, modifier = Modifier.width(140.dp)) }
            }
        }

        if (problems.isNotEmpty()) {
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Tomato) {
                problems.forEach { GameText(it, color = GameColors.White, weight = FontWeight.Black) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton("Save item", {
                val local = mutableListOf<String>()
                val frequency: Frequency? = when {
                    type.measure != Measure.CHECK_INS -> null
                    !hourly -> Frequency.Daily
                    else -> {
                        val from = fromText.trim().toIntOrNull()
                        val until = untilText.trim().toIntOrNull()
                        if (from == null || until == null || from !in 0..23 || until !in 0..23 || from > until) {
                            local += "Hours must be 0 to 23, with the first no later than the last."
                            null
                        } else Frequency.Hourly(from, until)
                    }
                }
                val target = if (type.measure == Measure.MINUTES) {
                    targetHours.trim().toDoubleOrNull()?.takeIf { it > 0 }?.let { (it * 60).toLong() }
                        .also { if (it == null) local += "The target must be a number of hours." }
                } else null
                problems = local.ifEmpty {
                    onSave(
                        SelfDevItem(
                            id = "",
                            typeId = type.id,
                            title = title,
                            fields = type.fields.associate { it.key to (fields[it.key] ?: "") },
                            steps = if (type.measure == Measure.STEPS) steps.map { Step(it) } else emptyList(),
                            frequency = frequency,
                            targetMinutes = target,
                        ),
                    )
                }
            }, background = GameColors.Mint, tilt = -1f)
            GameButton("Cancel", onCancel)
        }
    }
}

/** A new type: a template for items. [onSave] returns the problems; an empty list means it was saved. */
@Composable
fun NewTypeForm(
    onSave: (ItemType) -> List<String>,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val measures = listOf(Measure.STEPS, Measure.CHECK_INS, Measure.MINUTES)
    val colors = listOf(0xFF1240E0, 0xFF7B3FE4, 0xFFE4572E, 0xFF2E9E5B, 0xFFD62F7F, 0xFF00838F)
    var name by remember { mutableStateOf("") }
    var measureIndex by remember { mutableStateOf(0) }
    var stepName by remember { mutableStateOf("Step") }
    val labels = remember { mutableStateListOf<String>() }
    var colorIndex by remember { mutableStateOf(0) }
    var problems by remember { mutableStateOf(emptyList<String>()) }
    val measure = measures[measureIndex]

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GameCard(Modifier.fillMaxWidth(), background = Color(colors[colorIndex])) {
            GameChip("New type", GameColors.Sun)
            GameText(name.ifBlank { "Name the type" }, size = 30.sp, color = GameColors.White, display = true)
        }

        GameCard(Modifier.fillMaxWidth()) {
            Labeled("Name, like Podcasts or Workouts") { GameTextField(name, { name = it }, modifier = Modifier.fillMaxWidth()) }
            Labeled("Progress is measured by") {
                GameSegmented(listOf("Steps", "Check-ins", "Minutes"), measureIndex, { measureIndex = it })
            }
            if (measure == Measure.STEPS) {
                Labeled("A step is called") { GameTextField(stepName, { stepName = it }, modifier = Modifier.width(200.dp)) }
            }
            Labeled("Colour") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEachIndexed { i, c ->
                        Box(
                            Modifier.size(32.dp).background(Color(c), CircleShape)
                                .border(if (i == colorIndex) 4.dp else 2.dp, GameColors.Ink, CircleShape)
                                .clickable { colorIndex = i },
                        )
                    }
                }
            }
        }

        GameCard(Modifier.fillMaxWidth()) {
            SectionTitle("Extra fields")
            GameText("Things every item of this type has, like a book's Author.", size = 12.sp, color = GameColors.Muted)
            labels.forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameTextField(label, { labels[i] = it }, modifier = Modifier.weight(1f))
                    GameButton("×", { labels.removeAt(i) })
                }
            }
            GameButton("+ Add field", { labels.add("") })
        }

        if (problems.isNotEmpty()) {
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Tomato) {
                problems.forEach { GameText(it, color = GameColors.White, weight = FontWeight.Black) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton("Save type", {
                problems = onSave(
                    ItemType(
                        id = "",
                        name = name,
                        measure = measure,
                        colorHex = colors[colorIndex],
                        stepName = if (measure == Measure.STEPS) stepName else "Step",
                        fields = labels.map { FieldSpec(keyOf(it), it.trim()) },
                    ),
                )
            }, background = GameColors.Mint, tilt = -1f)
            GameButton("Cancel", onCancel)
        }
    }
}

/** "Release year" → "release-year". */
private fun keyOf(label: String): String =
    label.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')