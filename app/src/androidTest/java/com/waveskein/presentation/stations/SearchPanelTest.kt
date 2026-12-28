package com.waveskein.presentation.stations

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.presentation.FakeHistory
import com.waveskein.presentation.FakeStations
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun typingGoesOnAfterTheAppliedSearch() {
        val viewModel = SearchViewModel(FakeStations(emptyList()), FakeHistory())
        composeRule.setContent {
            WaveSkeinTheme { SearchPanel("jazz", onApply = {}, onDismiss = {}, viewModel) }
        }

        composeRule.onNode(hasSetTextAction()).assertIsFocused().performTextInput(" fm")

        composeRule.onNodeWithText("jazz fm").assertExists()
    }
}
