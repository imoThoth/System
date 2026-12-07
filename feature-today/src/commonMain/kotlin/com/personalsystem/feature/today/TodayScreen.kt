package com.personalsystem.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.Badges
import com.personalsystem.core.CampaignMap
import com.personalsystem.core.CampaignRules
import com.personalsystem.core.Levels
import com.personalsystem.core.Part
import com.personalsystem.core.PartStatus
import com.personalsystem.core.Ranks
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.core.Timetable
import com.personalsystem.core.XpEntry
import com.personalsystem.core.XpLog
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import com.personalsystem.ui.SectionTitle

/**
 * The first screen: the player card, the motto, today's quests, this week's stage of each campaign,
 * and today's XP log. [titles] maps quest, item and campaign ids to names. [statuses] is
 * campaign id → week → part → status.
 */
@Composable
fun TodayScreen(
    motto: String,
    xp: Long,
    streak: Int,
    todayXp: Long,
    earnedBadges: Map<String, Long>,
    running: Task?,
    quests: List<Task>,
    campaigns: List<Timetable>,
    statuses: Map<String, Map<Int, Map<Part, PartStatus>>>,
    log: List<XpEntry>,
    titles: Map<String, String>,
    now: Long,
    today: Long,
    timeOfDay: (Long) -> String,
    onOpenQuest: (String) -> Unit,
    onOpenTimetable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = Levels.level(xp)

    Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        // The player card.
        Column(Modifier.width(300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Grape, tilt = -0.6f) {
                GameChip("Level $level", GameColors.Sun)
                GameText(Ranks.title(level), size = 30.sp, color = GameColors.White, display = true)
                GameBar(Levels.progressInLevel(xp), GameColors.Sun, height = 14.dp, track = GameColors.White)
                GameText("$xp XP · ${Levels.xpToNextLevel(xp)} XP to go", size = 13.sp, color = Color(0xFFEDE4FF))
                Ranks.next(level)?.let { (at, name) -> GameText("$name at level $at", size = 12.sp, color = Color(0xFFEDE4FF)) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("$streak", if (streak == 1) "day streak" else "days streak", GameColors.Sun, -2f)
                    Tile(signed(todayXp), "XP today", GameColors.Mint, 1.5f)
                }
            }
            GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("Badges")
                Badges.all.forEach { b ->
                    val earned = b.id in earnedBadges
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.size(36.dp).background(if (earned) GameColors.Sun else GameColors.Track, CircleShape)
                                .border(2.dp, GameColors.Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { GameText(if (earned) "★" else "?", weight = FontWeight.Black) }
                        Column {
                            GameText(b.name, weight = FontWeight.Black, color = if (earned) GameColors.Ink else GameColors.Muted)
                            GameText(b.description, size = 12.sp, color = GameColors.Muted)
                        }
                    }
                }
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            GameText("Today", size = 44.sp, display = true)
            GameCard(Modifier.fillMaxWidth(), tilt = -0.6f) { GameText(motto, size = 17.sp) }

            // Today's quests: the running one, then those due today or overdue.
            GameCard(Modifier.fillMaxWidth(), background = GameColors.Sun, tilt = 0.4f) {
                SectionTitle("Today's quests")
                running?.let { r ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameChip("Running", GameColors.Tomato, GameColors.White)
                        Column(Modifier.weight(1f)) {
                            GameText(r.name, weight = FontWeight.Black)
                            GameText(linkText(r.link, titles), size = 12.sp, color = GameColors.Muted)
                        }
                        GameText(clock(r.countdown.remaining(now)), weight = FontWeight.Black)
                        GameButton("Resume", { onOpenQuest(r.id) }, background = GameColors.Ink, contentColor = GameColors.White)
                    }
                }
                val due = quests
                    .filter { !it.isDone && it.id != running?.id && (it.dueEpochDay ?: Long.MAX_VALUE) <= today }
                    .sortedWith(compareBy<Task>({ it.dueEpochDay }, { -it.priority.ordinal }))
                if (running == null && due.isEmpty()) {
                    GameText("Nothing due today. Pick a quest from the board, or start a free timer.", color = GameColors.Muted)
                }
                due.forEach { q ->
                    val overdue = (q.dueEpochDay ?: today) < today
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (overdue) GameChip("Overdue", GameColors.Tomato, GameColors.White) else GameChip("Due today", GameColors.White)
                        Column(Modifier.weight(1f)) {
                            GameText(q.name, weight = FontWeight.Black)
                            GameText(linkText(q.link, titles), size = 12.sp, color = GameColors.Muted)
                        }
                        GameText(clock(q.countdown.remaining(now)), weight = FontWeight.Black)
                        GameButton("Start", { onOpenQuest(q.id) })
                    }
                }
            }

            // This week's stage of each live campaign.
            if (campaigns.isNotEmpty()) {
                GameCard(Modifier.fillMaxWidth(), background = Color(0xFFFFF9EC)) {
                    SectionTitle("This week's stage")
                    campaigns.forEach { t ->
                        val week = CampaignMap.currentWeek(t, today)
                        val deadline = CampaignRules.deadline(t)
                        val st = statuses[t.id].orEmpty()
                        Column(
                            Modifier.fillMaxWidth().background(GameColors.White, RoundedCornerShape(12.dp))
                                .border(2.dp, GameColors.Ink, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenTimetable).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GameChip(t.title, GameColors.Cobalt, GameColors.White)
                                when {
                                    CampaignRules.isComplete(t, st) -> GameChip("Complete!", GameColors.Mint)
                                    deadline != null && today < deadline -> GameChip("${deadline - today} days left", GameColors.Tomato, GameColors.White)
                                }
                            }
                            if (week == null) {
                                GameText(if (deadline != null && today >= deadline) "Campaign over" else "Not started yet", color = GameColors.Muted)
                            } else {
                                GameText("Stage ${week + 1}: ${t.weeks[week].title}", size = 18.sp, display = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Part.entries.forEach { part ->
                                        val s = st[week]?.get(part) ?: PartStatus.TODO
                                        GameChip(
                                            "${part.name.lowercase().replaceFirstChar(Char::uppercase)}: ${s.label}",
                                            when (s) {
                                                PartStatus.DONE -> GameColors.Mint
                                                PartStatus.IN_PROGRESS -> GameColors.Sun
                                                PartStatus.TODO -> GameColors.Track
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's XP log, newest first.
            GameCard(Modifier.fillMaxWidth()) {
                SectionTitle("Today's XP log")
                if (log.isEmpty()) GameText("No XP yet today. Finish a quest or check in on a habit.", color = GameColors.Muted)
                log.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameText(timeOfDay(e.at), size = 12.sp, color = GameColors.Muted, modifier = Modifier.width(48.dp))
                        GameText(XpLog.label(e.key, titles), modifier = Modifier.weight(1f))
                        GameChip(signed(e.xp), if (e.xp >= 0) GameColors.Mint else GameColors.Tomato, if (e.xp >= 0) GameColors.Ink else GameColors.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(big: String, label: String, background: Color, tilt: Float) {
    GameCard(background = background, tilt = tilt) {
        GameText(big, size = 22.sp, display = true)
        GameText(label, size = 12.sp)
    }
}

private fun linkText(link: TaskLink, titles: Map<String, String>): String = when (link) {
    TaskLink.Standalone -> "Side quest"
    is TaskLink.SelfDevelopment -> titles[link.itemId] ?: "Self development"
    is TaskLink.Timetable -> "${titles[link.timetableId] ?: link.timetableId} · ${link.part.name.lowercase()}"
}

private val PartStatus.label get() = when (this) {
    PartStatus.TODO -> "To do"
    PartStatus.IN_PROGRESS -> "In progress"
    PartStatus.DONE -> "Done"
}

private fun signed(xp: Long): String = if (xp >= 0) "+$xp" else "−${-xp}"

/** 125_000 ms → "02:05"; an hour or more → "1:02:05". */
private fun clock(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    fun pad(n: Long) = n.toString().padStart(2, '0')
    return if (h > 0) "$h:${pad(m)}:${pad(sec)}" else "${pad(m)}:${pad(sec)}"
}