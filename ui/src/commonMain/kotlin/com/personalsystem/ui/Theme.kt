package com.personalsystem.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.personalsystem.ui.resources.Res
import com.personalsystem.ui.resources.bungee_regular
import com.personalsystem.ui.resources.nunito_black
import com.personalsystem.ui.resources.nunito_bold
import com.personalsystem.ui.resources.nunito_extrabold
import org.jetbrains.compose.resources.Font

/** The game look's colours. Text on a coloured fill uses [Ink] unless the fill is dark. */
object GameColors {
    val Ink = Color(0xFF1B1B3A)
    val Paper = Color(0xFFFFF4DC)
    val PaperDots = Color(0xFFF2DDB0)
    val Tomato = Color(0xFFFF5A36)
    val Sun = Color(0xFFFFC53D)
    val Grape = Color(0xFF6A48F0)
    val Mint = Color(0xFF9EDFD6)
    val Teal = Color(0xFF0F6E56)
    val Cobalt = Color(0xFF1240E0)
    val Leaf = Color(0xFF2A7A46)
    val Muted = Color(0xFF4A4466)
    val Track = Color(0xFFF3EEE2)
    val White = Color(0xFFFFFFFF)
}

data class GameFonts(val display: FontFamily, val body: FontFamily)

val LocalGameFonts = staticCompositionLocalOf { GameFonts(FontFamily.Default, FontFamily.Default) }

/** Wrap the whole app in this so every screen gets the Bungee and Nunito fonts. */
@Composable
fun GameTheme(content: @Composable () -> Unit) {
    val fonts = GameFonts(
        display = FontFamily(Font(Res.font.bungee_regular)),
        body = FontFamily(
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
            Font(Res.font.nunito_black, FontWeight.Black),
        ),
    )
    CompositionLocalProvider(LocalGameFonts provides fonts, content = content)
}
