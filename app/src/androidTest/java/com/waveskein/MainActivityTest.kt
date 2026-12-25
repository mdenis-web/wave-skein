package com.waveskein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.presentation.splash.SPLASH_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val SPLASH_TIMEOUT_MS = 10_000L

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tabsOpenTheirScreens() {
        val context = composeRule.activity
        // The splash screen does not let touches through.
        composeRule.waitUntil(SPLASH_TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(SPLASH_TAG).fetchSemanticsNodes().isEmpty()
        }
        acceptDisclaimer()
        composeRule.onNodeWithContentDescription("WaveSkein").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.nav_radio)).assertIsSelected()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search)).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.nav_favorites)).performClick()

        composeRule.onNodeWithText(context.getString(R.string.nav_favorites)).assertIsSelected()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search)).assertDoesNotExist()
    }

    /** It is shown only once, so another test may have accepted it already. */
    private fun acceptDisclaimer() {
        composeRule.waitForIdle()
        val button = composeRule.onAllNodesWithText(composeRule.activity.getString(R.string.disclaimer_accept))
        if (button.fetchSemanticsNodes().isEmpty()) return
        button[0].performClick()
        composeRule.waitUntil { button.fetchSemanticsNodes().isEmpty() }
    }
}
