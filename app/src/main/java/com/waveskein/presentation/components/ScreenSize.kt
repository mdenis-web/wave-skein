package com.waveskein.presentation.components

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

private val LOW_SCREEN = 480.dp

/** True on a phone on its side, where panels and bars must leave room for the content. */
@Composable
@ReadOnlyComposable
fun isLowScreen(): Boolean = LocalWindowInfo.current.containerDpSize.height < LOW_SCREEN
