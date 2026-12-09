@file:OptIn(ExperimentalLayoutApi::class)

package com.personalsystem.feature.selfdev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import com.personalsystem.core.Dates
import com.personalsystem.core.Frequency
import com.personalsystem.core.Habit
import com.personalsystem.core.ItemProgress
import com.personalsystem.core.ItemType
import com.personalsystem.core.Measure
import com.personalsystem.core.PartStatus
import com.personalsystem.core.SelfDev
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.XpRules
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.GameTextField
import com.personalsystem.ui.Labeled
import com.personalsystem.ui.ListDetail
import com.personalsystem.ui.SectionTitle
import com.personalsystem.ui.isCompact

/**
 * Self development: items grouped by type in the list, and the selected item's page or a form.
 * [checkIns] is item id → day → hours. [minutes] is item id → minutes from finished linked quests.
 * Laptop: side by side. Phone: the list, then an item or a form full screen.
 */
@Composable
fun SelfDevScreen(
    types: List<ItemType>,
    items: List<SelfDevItem>,
    checkIns: Map<String, Map<Long, Set<Int>>>,
    minutes: Map<String, Long>,
    today: Long,
    canCheckIn: (SelfDevItem, Int) -> Boolean,
    onCycleStep: (itemId: String, index: Int) -> Unit,
    onSaveRecord: (itemId: String, index: Int, record: String) -> Unit,
    onToggleCheckIn: (itemId: String, hour: Int) -> Unit,
    onCreateItem: (SelfDevItem) -> List<String>,
    onCreateType: (ItemType) -> List<String>,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember { mutableStateOf(items.firstOrNull()?.id) }
    var form by remember { mutableStateOf<String?>(null) } // null, "item" or "type"
    var picked by remember { mutableStateOf(false) }       // on a phone: an item is open full screen
    val selected = items.firstOrNull { it.id == selectedId } ?: items.firstOrNull()
    val selectedType = selected?.let { s -> types.firstOrNull { it.id == s.typeId } }

    ListDetail(
        showDetail = form != null || (picked && selected != null),
        onBack = { if (form == "type") form = "item" else { form = null; picked = false } },
        modifier = modifier,
        listWidth = 280.dp,
        list = { m ->
            Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GameButton("+ New item", { form = "item" }, Modifier.fillMaxWidth(), background = GameColors.Sun, tilt = -1f)
                types.forEach { type ->
                    val ofType = items.filter { it.typeId == type.id }
                    GameCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameChip(type.name, Color(type.colorHex), GameColors.White)
                            GameText("${ofType.size}", size = 12.sp, color = GameColors.Muted)
                        }
                        if (ofType.isEmpty()) GameText("Nothing yet.", size = 12.sp, color = GameColors.Muted)
                        ofType.forEach { item ->
                            val itemCheckIns = checkIns[item.id].orEmpty()
                            val p = SelfDev.progress(item, type, minutes[item.id] ?: 0, today, itemCheckIns)
                            val on = form == null && item.id == selected?.id
                            Column(
                                Modifier.fillMaxWidth().background(if (on) Color(0xFFE4EAFF) else GameColors.White, RoundedCornerShape(12.dp))
                                    .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp))
                                    .clickable { selectedId = item.id; form = null; picked = true }.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                GameText(item.title, size = 15.sp, weight = FontWeight.Black)
                                GameBar(p.fraction, Color(type.colorHex), height = 10.dp, track = GameColors.White)
                                GameText(summary(item, type, p, itemCheckIns, today), size = 12.sp, color = GameColors.Muted)
                            }
                        }
                    }
                }
            }
        },
        detail = { m ->
            when {
                form == "item" -> NewItemForm(
                    types = types,
                    onSave = { item -> onCreateItem(item).also { if (it.isEmpty()) form = null } },
                    onNewType = { form = "type" },
                    onCancel = { form = null },
                    modifier = m,
                )
                form == "type" -> NewTypeForm(
                    onSave = { t -> onCreateType(t).also { if (it.isEmpty()) form = "item" } },
                    onCancel = { form = "item" },
                    modifier = m,
                )
                selected == null || selectedType == null -> GameCard(m) {
                    GameText("Nothing here yet", size = 30.sp, display = true)
                    GameText("Press + New item to add a habit, a book, a course or anything else.", color = GameColors.Muted)
                }
                else -> ItemPage(
                    item = selected,
                    type = selectedType,
                    checkIns = checkIns[selected.id].orEmpty(),
                    minutes = minutes[selected.id] ?: 0,
                    today = today,
                    canCheckIn = canCheckIn,
                    onCycleStep = onCycleStep,
                    onSaveRecord = onSaveRecord,
                    onToggleCheckIn = onToggleCheckIn,
                    modifier = m,
                )
            }
        },
    )
}

@Composable
private fun ItemPage(
    item: SelfDevItem,
    type: ItemType,
    checkIns: Map<Long, Set<Int>>,
    minutes: Long,
    today: Long,
    canCheckIn: (SelfDevItem, Int) -> Boolean,
    onCycleStep: (String, Int) -> Unit,
    onSaveRecord: (String, Int, String) -> Unit,
    onToggleCheckIn: (String, Int) -> Unit,
    modifier: Modifier,
) {
    val color = Color(type.colorHex)
    val habit = SelfDev.habitOf(item, checkIns)
    val p = SelfDev.progress(item, type, minutes, today, checkIns)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        GameCard(Modifier.fillMaxWidth(), background = color) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GameChip(type.name, GameColors.Sun)
                if (SelfDev.isComplete(item, type)) GameChip("Complete!", GameColors.Mint)
            }
            GameText(item.title, size = if (isCompact) 24.sp else 30.sp, color = GameColors.White, display = true)
            type.fields.forEach { f ->
                item.fields[f.key]?.takeIf { it.isNotBlank() }?.let { GameText("${f.label}: $it", color = Color(0xFFF2F2F2)) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (type.measure) {
                    Measure.STEPS -> Tile("${p.done}/${p.total}", "${type.stepName.lowercase()}s done", GameColors.White, -2f)
                    Measure.CHECK_INS -> {
                        Tile("${habit?.streak(today) ?: 0}", "day streak", GameColors.Sun, -2f)
                        Tile("${p.done}/${p.total}", "today", GameColors.White, 1.5f)
                    }
                    Measure.MINUTES -> Tile("${p.done}/${p.total}", "minutes", GameColors.White, -2f)
                }
                Tile(hoursText(minutes), "h from quests", GameColors.Mint, -1f)
            }
        }

        when (type.measure) {
            Measure.STEPS -> Steps(item, type, color, onCycleStep, onSaveRecord)
            Measure.CHECK_INS -> if (habit != null) CheckIns(item, habit, color, today, canCheckIn, onToggleCheckIn)
            Measure.MINUTES -> GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("Target")
                GameBar(p.fraction, color, height = 16.dp)
                GameText("Finish quests linked to this item to fill the bar.", color = GameColors.Muted)
            }
        }
    }
}

@Composable
private fun Steps(
    item: SelfDevItem,
    type: ItemType,
    color: Color,
    onCycleStep: (String, Int) -> Unit,
    onSaveRecord: (String, Int, String) -> Unit,
) {
    GameCard(Modifier.fillMaxWidth(), background = Color(0xFFFFF9EC)) {
        SectionTitle("Route")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item.steps.forEachIndexed { i, s ->
                val done = s.status == PartStatus.DONE
                Box(
                    Modifier.size(40.dp).background(if (done) color else GameColors.White, CircleShape)
                        .border(3.dp, if (done) GameColors.Ink else color, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { GameText("${i + 1}", size = 14.sp, color = if (done) GameColors.White else color, display = true) }
            }
        }
    }
    item.steps.forEachIndexed { i, s ->
        var record by remember(item.id, i, s.record) { mutableStateOf(s.record) }
        GameCard(Modifier.fillMaxWidth(), tilt = if (i % 2 == 0) -0.3f else 0.3f) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GameChip("${type.stepName} ${i + 1}", GameColors.Sun)
                if (s.status == PartStatus.DONE) GameChip("+${XpRules.STEP_DONE} XP", GameColors.Mint)
            }
            GameText(s.title, size = 22.sp, display = true)
            Labeled("Your record") { GameTextField(record, { record = it }, modifier = Modifier.fillMaxWidth()) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton(
                    s.status.label, { onCycleStep(item.id, i) },
                    background = when (s.status) {
                        PartStatus.TODO -> GameColors.White
                        PartStatus.IN_PROGRESS -> GameColors.Sun
                        PartStatus.DONE -> GameColors.Mint
                    },
                )
                if (record != s.record) {
                    GameButton("Save record", { onSaveRecord(item.id, i, record) }, background = GameColors.Cobalt, contentColor = GameColors.White)
                }
            }
        }
    }
}

@Composable
private fun CheckIns(
    item: SelfDevItem,
    habit: Habit,
    color: Color,
    today: Long,
    canCheckIn: (SelfDevItem, Int) -> Boolean,
    onToggle: (String, Int) -> Unit,
) {
    val todays = habit.checkIns[today].orEmpty()
    when (val f = habit.frequency) {
        Frequency.Daily -> GameCard(Modifier.fillMaxWidth()) {
            SectionTitle("Today")
            val done = 0 in todays
            GameButton(
                if (done) "Checked in ✓  (press to undo)" else "Check in for today",
                { onToggle(item.id, 0) },
                background = if (done) GameColors.Mint else GameColors.Sun,
                tilt = -1f,
            )
            GameText(
                "+${XpRules.DAILY_CHECK_IN} XP a day · +${XpRules.STREAK_BONUS} XP every ${XpRules.STREAK_EVERY} days in a row",
                size = 12.sp, color = GameColors.Muted,
            )
        }
        is Frequency.Hourly -> GameCard(Modifier.fillMaxWidth()) {
            SectionTitle("Today: every hour from ${f.fromHour}:00 to ${f.untilHour}:00")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                f.hours.forEach { h ->
                    val done = h in todays
                    val open = canCheckIn(item, h)
                    Column(
                        Modifier.width(60.dp)
                            .background(if (done) color else if (open) GameColors.White else GameColors.Track, RoundedCornerShape(10.dp))
                            .border(2.dp, GameColors.Ink, RoundedCornerShape(10.dp))
                            .clickable(enabled = open) { onToggle(item.id, h) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GameText("$h:00", size = 12.sp, color = if (done) GameColors.White else GameColors.Ink, weight = FontWeight.Black)
                        GameText(if (done) "✓" else if (open) "check" else "later", size = 11.sp, color = if (done) GameColors.White else GameColors.Muted)
                    }
                }
            }
            GameText(
                "Every hour must be checked in for the day to count. +${XpRules.HOURLY_CHECK_IN} XP an hour.",
                size = 12.sp, color = GameColors.Muted,
            )
        }
    }

    GameCard(Modifier.fillMaxWidth(), background = Color(0xFFFFF9EC)) {
        SectionTitle("Last 14 days")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (13 downTo 0).forEach { back ->
                val d = today - back
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier.size(28.dp).background(if (habit.isDayComplete(d)) color else GameColors.White, RoundedCornerShape(6.dp))
                            .border(2.dp, GameColors.Ink, RoundedCornerShape(6.dp)),
                    )
                    GameText(Dates.short(d), size = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun Tile(big: String, label: String, background: Color, tilt: Float) {
    GameCard(background = background, tilt = tilt) {
        GameText(big, size = 20.sp, display = true)
        GameText(label, size = 12.sp)
    }
}

private fun summary(item: SelfDevItem, type: ItemType, p: ItemProgress, checkIns: Map<Long, Set<Int>>, today: Long): String =
    when (type.measure) {
        Measure.STEPS -> "${p.done}/${p.total} ${type.stepName.lowercase()}s"
        Measure.CHECK_INS -> "${SelfDev.habitOf(item, checkIns)?.streak(today) ?: 0} day streak · today ${p.done}/${p.total}"
        Measure.MINUTES -> "${p.done}/${p.total} min"
    }

private val PartStatus.label get() = when (this) {
    PartStatus.TODO -> "To do"
    PartStatus.IN_PROGRESS -> "In progress"
    PartStatus.DONE -> "Done"
}

/** 600 → "10", 45 → "0.7": whole hours when exact, otherwise one decimal. */
private fun hoursText(minutes: Long): String =
    if (minutes % 60 == 0L) "${minutes / 6 / 10.0}".let { "${minutes / 60}" } else "${minutes / 6 / 10.0}"