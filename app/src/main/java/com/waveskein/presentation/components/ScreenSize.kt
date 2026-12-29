package com.waveskein.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val LOW_SCREEN = 480.dp

/** Above the keyboard, a text field, a list and a row of buttons need more than this. */
private val LOW_SCREEN_WITH_KEYBOARD = 600.dp

/** Below this a text field and one row of buttons take all the space above the keyboard. */
private val TOO_LOW_SCREEN = 320.dp
private val WIDE_SCREEN = 600.dp
private const val LARGE_SCREEN_DP = 600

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

/** True when the keyboard leaves room only for the most important things, as on a phone on its side. */
@Composable
fun isTooLowScreen(): Boolean {
    val density = LocalDensity.current
    val keyboardHeight = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val height = LocalWindowInfo.current.containerDpSize.height - keyboardHeight
    return height / density.fontScale.coerceAtLeast(1f) < TOO_LOW_SCREEN
}

/** True on a tablet, an unfolded phone and a phone on its side. */
@Composable
@ReadOnlyComposable
fun isWideScreen(): Boolean = LocalWindowInfo.current.containerDpSize.width >= WIDE_SCREEN

/**
 * True on a tablet and an unfolded phone, however they are held.
 * The app always turns there: both sides are long enough, and Android 16 and newer ignore a fixed orientation.
 */
fun Configuration.isLargeScreen(): Boolean = smallestScreenWidthDp >= LARGE_SCREEN_DP
