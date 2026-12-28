package com.waveskein.presentation.splash

import androidx.compose.runtime.compositionLocalOf

/**
 * True while the splash animation runs over the screen. Heavy content, such as the station list, waits for its end:
 * it is built on the same thread that moves the animation, and would make it stutter.
 */
val LocalIsCovered = compositionLocalOf { false }
