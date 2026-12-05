package com.personalsystem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A text box in the game look: thick outline, rounded, bold text. */
@Composable
fun GameTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val fonts = LocalGameFonts.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .background(GameColors.White, shape)
            .border(3.dp, GameColors.Ink, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        singleLine = singleLine,
        minLines = minLines,
        textStyle = TextStyle(color = GameColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, fontFamily = fonts.body),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) GameText(placeholder, color = GameColors.Muted)
                inner()
            }
        },
    )
}

/** A row of buttons where exactly one is picked. The picked one is yellow and tilted. */
@Composable
fun GameSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            GameButton(label, { onSelect(i) }, Modifier.weight(1f), background = if (on) GameColors.Sun else GameColors.White, tilt = if (on) -2f else 0f)
        }
    }
}

/** A bold label above a field. */
@Composable
fun Labeled(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GameText(label, weight = FontWeight.Black)
        content()
    }
}