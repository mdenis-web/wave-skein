package com.waveskein.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TEXT = 4.5f
private const val CONTROL = 3f

/** The limits are from WCAG 2.2, level AA. */
class ContrastTest {
    @Test
    fun `light theme is easy to read`() = check(LiteWaveScheme, LiteWaveColors)

    @Test
    fun `dark theme is easy to read`() = check(DarkWaveScheme, DarkWaveColors)

    private fun check(scheme: ColorScheme, colors: WaveSkeinColors) {
        val backgrounds = mapOf(
            "background" to scheme.background,
            "surface" to scheme.surface,
            "surfaceVariant" to scheme.surfaceVariant,
            "player" to colors.miniPlayerBackground,
        )
        backgrounds.forEach { (name, background) ->
            assertContrast("text on $name", scheme.onSurface, background, TEXT)
            assertContrast("details on $name", scheme.onSurfaceVariant, background, TEXT)
            assertContrast("accent on $name", scheme.primary, background, TEXT)
            assertContrast("error on $name", scheme.error, background, TEXT)
            assertContrast("border on $name", scheme.outline, background, CONTROL)
            assertContrast("focus ring on $name", scheme.secondary, background, CONTROL)
            assertContrast("heart on $name", colors.favorite, background, CONTROL)
        }
        colors.gradient.forEach { assertContrast("button text", scheme.onPrimary, it, TEXT) }
        colors.splashBackground.forEach { assertContrast("waves", scheme.primary, it, CONTROL) }
        assertContrast("menu", colors.chromeText, colors.chromeBackground, TEXT)
        colors.navActiveBackground.forEach {
            assertContrast("selected menu item", colors.navActive, it.compositeOver(colors.chromeBackground), TEXT)
        }
        val selected = colors.chipActiveBackground.compositeOver(scheme.surface)
        assertContrast("selected row", scheme.onSurface, selected, TEXT)
        assertContrast("details of the selected row", colors.chipActiveText, selected, TEXT)
        assertContrast("icon of the selected row", colors.chipActiveBorder, selected, CONTROL)
    }

    private fun assertContrast(name: String, front: Color, back: Color, limit: Float) {
        val (dark, light) = listOf(front.luminance(), back.luminance()).sorted()
        val contrast = (light + 0.05f) / (dark + 0.05f)
        assertTrue("$name: $contrast is less than $limit", contrast >= limit)
    }
}
