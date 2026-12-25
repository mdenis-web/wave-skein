package com.waveskein.presentation.stations

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.domain.model.StationFilter
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FilterPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun genreIsFoundInTheListAndApplied() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var applied: StationFilter? = null
        composeRule.setContent {
            WaveSkeinTheme {
                FilterPanel(StationFilter(countryCodes = setOf("DE")), onApply = { applied = it }, onDismiss = {})
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.filter_genre_any)).performClick()
        val genre = context.getString(R.string.genre_smooth_jazz)
        composeRule.onNode(hasSetTextAction()).performTextInput(genre)
        // The dialog moves together with the keyboard, and a click could miss the button.
        Espresso.closeSoftKeyboard()
        composeRule.onNode(hasText(genre) and isToggleable()).performClick()
        // The window is above the panel, and both have this button.
        composeRule.onAllNodesWithText(context.getString(R.string.apply)).onLast().performClick()
        composeRule.onNodeWithText(context.getString(R.string.apply)).performClick()

        composeRule.waitForIdle()
        assertEquals(StationFilter(countryCodes = setOf("DE"), genres = setOf("smooth jazz")), applied)
    }
}
