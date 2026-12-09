package com.personalsystem.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Android's window size classes, by width: under 600dp, 600 to 840dp, and 840dp or more. */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

fun widthClassOf(width: Dp): WidthClass = when {
    width < 600.dp -> WidthClass.COMPACT
    width < 840.dp -> WidthClass.MEDIUM
    else -> WidthClass.EXPANDED
}

/** The current width class. Set once by [AdaptiveRoot]; read anywhere below it. */
val LocalWidthClass = staticCompositionLocalOf { WidthClass.EXPANDED }

val isCompact: Boolean
    @Composable @ReadOnlyComposable get() = LocalWidthClass.current == WidthClass.COMPACT

/** Space around a page: less on a phone. */
val pagePadding: Dp
    @Composable @ReadOnlyComposable get() = if (isCompact) 12.dp else 24.dp

/** Measures the window once and tells everything below which width class it's in. */
@Composable
fun AdaptiveRoot(content: @Composable () -> Unit) {
    BoxWithConstraints {
        CompositionLocalProvider(LocalWidthClass provides widthClassOf(maxWidth)) { content() }
    }
}

/**
 * Android's list-detail layout. Medium and expanded: the list and the detail side by side.
 * Compact: one at a time. [showDetail] picks which, and Back (the button or the phone's Back) calls [onBack].
 */
@Composable
fun ListDetail(
    showDetail: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    listWidth: Dp = 280.dp,
    list: @Composable (Modifier) -> Unit,
    detail: @Composable (Modifier) -> Unit,
) {
    val widthClass = LocalWidthClass.current
    val pad = pagePadding
    if (widthClass == WidthClass.COMPACT) {
        PlatformBackHandler(enabled = showDetail, onBack = onBack)
        Column(modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (showDetail) {
                GameButton("‹ Back", onBack)
                detail(Modifier.fillMaxWidth().weight(1f))
            } else {
                list(Modifier.fillMaxWidth().weight(1f))
            }
        }
    } else {
        val medium = widthClass == WidthClass.MEDIUM
        Row(modifier.fillMaxSize().padding(pad), horizontalArrangement = Arrangement.spacedBy(if (medium) 16.dp else 24.dp)) {
            list(Modifier.width(if (medium) minOf(listWidth, 240.dp) else listWidth).fillMaxHeight())
            detail(Modifier.weight(1f).fillMaxHeight())
        }
    }
}