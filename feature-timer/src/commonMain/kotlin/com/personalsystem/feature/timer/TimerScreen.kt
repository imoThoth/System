package com.personalsystem.feature.timer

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalsystem.core.FreeTimer
import com.personalsystem.ui.ComingSoonCard
import com.personalsystem.ui.GameBar
import com.personalsystem.ui.GameButton
import com.personalsystem.ui.GameCard
import com.personalsystem.ui.GameChip
import com.personalsystem.ui.GameColors
import com.personalsystem.ui.GameText
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * Phase 0: the free timer works end to end on the real countdown rules.
 * Task timers (boss fights) arrive with the to-do list in phase 1.
 */
@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    val clock = remember { TimeSource.Monotonic.markNow() }
    var now by remember { mutableLongStateOf(0L) }
    var minutes by remember { mutableLongStateOf(25L) }
    var timer by remember { mutableStateOf<FreeTimer?>(null) }
    var sessionCount by remember { mutableLongStateOf(0L) }

    val running = timer?.countdown?.isRunning == true
    LaunchedEffect(running) {
        while (running) {
            now = clock.elapsedNow().inWholeMilliseconds
            timer = timer?.let { it.copy(countdown = it.countdown.tick(now)) }
            delay(200)
        }
    }

    Row(modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ComingSoonCard("Open quests", "Phase 1", "Your tasks appear here with their countdowns once the to-do list ships.")
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            val t = timer
            val length = t?.countdown?.lengthMillis ?: (minutes * 60_000)
            val remaining = t?.countdown?.remaining(now) ?: length
            val finished = t?.countdown?.isFinished == true

            GameCard(Modifier.fillMaxWidth(), background = if (t == null) GameColors.Grape else GameColors.Mint) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameChip("Free timer", GameColors.White)
                    GameChip("No quest · no XP", GameColors.Ink, GameColors.White)
                }
                val onColor = if (t == null) GameColors.White else GameColors.Ink
                GameText(if (finished) "Time's up!" else if (t == null) "How long?" else "Just a timer", size = 30.sp, color = onColor, display = true)
                GameText(format(remaining), size = 104.sp, color = onColor, display = true)

                if (t == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        FreeTimer.QUICK_PICKS_MINUTES.forEach { m ->
                            val on = m == minutes
                            GameButton("$m min", { minutes = m }, background = if (on) GameColors.Sun else GameColors.White, tilt = if (on) -3f else 0f)
                        }
                    }
                    GameButton("Start", {
                        now = clock.elapsedNow().inWholeMilliseconds
                        sessionCount++
                        timer = FreeTimer.create(minutes).let { it.copy(countdown = it.countdown.start("free-$sessionCount", now)) }
                    }, background = GameColors.Ink, contentColor = GameColors.White)
                } else {
                    GameBar(1f - remaining.toFloat() / length, GameColors.Ink, height = 24.dp, track = GameColors.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        when {
                            finished -> GameButton("New free timer", { timer = null }, background = GameColors.Sun)
                            running -> GameButton("Pause", { timer = t.copy(countdown = t.countdown.pause(clock.elapsedNow().inWholeMilliseconds)) }, background = GameColors.Ink, contentColor = GameColors.White)
                            else -> {
                                GameButton("Resume", {
                                    now = clock.elapsedNow().inWholeMilliseconds
                                    sessionCount++
                                    timer = t.copy(countdown = t.countdown.start("free-$sessionCount", now))
                                }, background = GameColors.Ink, contentColor = GameColors.White)
                                GameButton("Stop", { timer = null })
                            }
                        }
                    }
                }
                GameText("Stops at 0 and is saved as a free session. Nothing is added to a campaign or the skill tree.", size = 14.sp, color = onColor)
            }

            ComingSoonCard(
                "Boss fights",
                "Phase 1",
                "Task countdowns with quest health, sessions you can delete (their time goes back on the countdown), and loot when a quest hits 0.",
                tilt = 0.5f,
            )
        }
    }
}

private fun format(millis: Long): String {
    val totalSeconds = (millis + 999) / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
