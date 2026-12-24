package com.waveskein.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Lite Wave or Dark Wave, following the system setting. */
@Composable
fun WaveSkeinTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalWaveSkeinColors provides if (darkTheme) DarkWaveColors else LiteWaveColors) {
        MaterialTheme(colorScheme = if (darkTheme) DarkWaveScheme else LiteWaveScheme, content = content)
    }
}

object WaveSkeinTheme {
    val colors: WaveSkeinColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWaveSkeinColors.current
}
