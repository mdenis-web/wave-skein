package com.waveskein.presentation.components

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val LOW_SCREEN = 480.dp

/** Above the keyboard, a text field, a list and a row of buttons need more than this. */
private val LOW_SCREEN_WITH_KEYBOARD = 600.dp
private val WIDE_SCREEN = 600.dp

/** True on a phone on its side, where panels and bars must leave room for the content. */
@Composable
@ReadOnlyComposable
fun isLowScreen(): Boolean = LocalWindowInfo.current.containerDpSize.height < LOW_SCREEN

/** True on a low screen, and also when large system text or the keyboard leaves too little height for the content. */
@Composable
@ReadOnlyComposable
fun isCrampedScreen(keyboardHeight: Dp = 0.dp): Boolean {
    val height = LocalWindowInfo.current.containerDpSize.height - keyboardHeight
    val limit = if (keyboardHeight > 0.dp) LOW_SCREEN_WITH_KEYBOARD else LOW_SCREEN
    return height / LocalDensity.current.fontScale.coerceAtLeast(1f) < limit
}

/** True on a tablet, an unfolded phone and a phone on its side. */
@Composable
@ReadOnlyComposable
fun isWideScreen(): Boolean = LocalWindowInfo.current.containerDpSize.width >= WIDE_SCREEN
