package com.personalsystem.ui

import androidx.compose.runtime.Composable

/** The phone's Back gesture or button. Does nothing on desktop. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
