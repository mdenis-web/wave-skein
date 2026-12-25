package com.waveskein.presentation.disclaimer

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DisclaimerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun onlyTheButtonClosesItEvenWithLargeText() {
        var accepted = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 3f)) {
                WaveSkeinTheme { DisclaimerDialog(onAccept = { accepted++ }, onLinkFailed = {}) }
            }
        }
        val button = composeRule.onNodeWithText(context.getString(R.string.disclaimer_accept))
        button.assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.disclaimer_intro)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.licenses_title)).performScrollTo().assertIsDisplayed()

        Espresso.pressBack()
        button.assertIsDisplayed()
        assertEquals(0, accepted)

        button.performClick()
        assertEquals(1, accepted)
    }
}
