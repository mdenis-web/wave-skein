package com.waveskein.presentation.components

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val LOW_SCREEN = 480.dp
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
    return height / LocalDensity.current.fontScale.coerceAtLeast(1f) < LOW_SCREEN
}

/** True on a tablet, an unfolded phone and a phone on its side. */
@Composable
@ReadOnlyComposable
fun isWideScreen(): Boolean = LocalWindowInfo.current.containerDpSize.width >= WIDE_SCREEN
