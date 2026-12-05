package com.personalsystem.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Body text in Nunito, or display text in Bungee when [display] is true. */
@Composable
fun GameText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Bold,
    color: Color = GameColors.Ink,
    display: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    val fonts = LocalGameFonts.current
    BasicText(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = if (display) FontWeight.Normal else weight,
            fontFamily = if (display) fonts.display else fonts.body,
        ),
    )
}

/** The flat, offset "sticker" shadow used on every card and button. */
fun Modifier.hardShadow(offset: Dp, cornerRadius: Dp, color: Color = GameColors.Ink): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        topLeft = Offset(offset.toPx(), offset.toPx()),
        size = size,
        cornerRadius = CornerRadius(cornerRadius.toPx()),
    )
}

/** The paper background with its dot grid. */
fun Modifier.dottedPaper(): Modifier = background(GameColors.Paper).drawBehind {
    val step = 22.dp.toPx()
    val r = 1.5.dp.toPx()
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) {
            drawCircle(GameColors.PaperDots, radius = r, center = Offset(x, y))
            x += step
        }
        y += step
    }
}

/** A thick-outlined card with a hard shadow. [tilt] is in degrees; small values (±1) look best. */
@Composable
fun GameCard(
    modifier: Modifier = Modifier,
    background: Color = GameColors.White,
    tilt: Float = 0f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .rotate(tilt)
            .hardShadow(5.dp, 16.dp)
            .background(background, shape)
            .border(3.dp, GameColors.Ink, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = GameColors.White,
    contentColor: Color = GameColors.Ink,
    tilt: Float = 0f,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .rotate(tilt)
            .hardShadow(3.dp, 14.dp)
            .clip(shape)
            .background(background)
            .border(3.dp, GameColors.Ink, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        GameText(text, weight = FontWeight.Black, color = contentColor)
    }
}

@Composable
fun GameChip(text: String, background: Color, contentColor: Color = GameColors.Ink, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .clip(shape)
            .background(background)
            .border(2.dp, GameColors.Ink, shape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        GameText(text, size = 12.sp, weight = FontWeight.Black, color = contentColor, maxLines = 1)
    }
}

/** A chunky progress bar. [fraction] is 0 to 1. */
@Composable
fun GameBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 12.dp, track: Color = GameColors.Track) {
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(track)
            .border(2.dp, GameColors.Ink, shape),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(color))
    }
}

/** The check mark in the app's logo. */
@Composable
fun CheckMark(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.8f, size.height * 0.3f)
        }
        drawPath(p, color, style = Stroke(width = size.width * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) = GameText(text, modifier, size = 16.sp, display = true)

/** A card that marks a section that arrives in a later phase. */
@Composable
fun ComingSoonCard(title: String, phase: String, description: String, modifier: Modifier = Modifier, tilt: Float = -0.5f) {
    GameCard(modifier.fillMaxWidth(), background = GameColors.White, tilt = tilt) {
        GameChip(phase, GameColors.Sun)
        GameText(title, size = 26.sp, display = true)
        GameText(description, size = 15.sp, color = GameColors.Muted)
    }
}
