package com.personalsystem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The dark top bar shared by every screen: logo, sections, streak and level. */
@Composable
fun GameTopBar(
    sections: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    streakDays: Int,
    level: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(GameColors.Ink)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(36.dp).rotate(-6f).clip(RoundedCornerShape(10.dp))
                .background(GameColors.Sun).border(2.dp, GameColors.White, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { CheckMark(GameColors.Ink, Modifier.size(22.dp)) }
        GameText("System", size = 20.sp, color = GameColors.White, display = true)
        Spacer(Modifier.width(8.dp))
        sections.forEachIndexed { i, name ->
            val on = i == selected
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .clip(shape)
                    .background(if (on) GameColors.Sun else Color.Transparent)
                    .border(2.dp, if (on) GameColors.White else Color.Transparent, shape)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                GameText(name, size = 14.sp, weight = FontWeight.Black, color = if (on) GameColors.Ink else GameColors.White)
            }
        }
        Spacer(Modifier.weight(1f))
        Pill("Streak $streakDays", GameColors.Tomato, GameColors.Ink)
        Pill("Lv $level", GameColors.Grape, GameColors.White)
    }
}

@Composable
private fun Pill(text: String, background: Color, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(18.dp)).background(background).heightIn(min = 36.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { GameText(text, size = 14.sp, weight = FontWeight.Black, color = color) }
}
