package com.waveskein.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenSizeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun keyboardMakesACommonPhoneCramped() = check(height = 800.dp, keyboard = 300.dp, isCramped = true)

    @Test
    fun keyboardLeavesEnoughSpaceOnATallScreen() = check(height = 1000.dp, keyboard = 320.dp, isCramped = false)

    @Test
    fun sameSpaceWithoutKeyboardIsNotCramped() = check(height = 500.dp, keyboard = 0.dp, isCramped = false)

    private fun check(height: Dp, keyboard: Dp, isCramped: Boolean) {
        var result: Boolean? = null
        val window = object : WindowInfo {
            override val isWindowFocused = true
            override val containerDpSize = DpSize(360.dp, height)
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalWindowInfo provides window) { result = isCrampedScreen(keyboard) }
        }
        composeRule.runOnIdle { assertEquals(isCramped, result) }
    }
}
