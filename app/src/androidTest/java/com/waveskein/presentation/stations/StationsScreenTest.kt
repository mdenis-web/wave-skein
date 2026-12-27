package com.waveskein.presentation.stations

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.ShownStations
import com.waveskein.domain.usecase.PlayStation
import com.waveskein.presentation.FakeCatalogSettings
import com.waveskein.presentation.FakeFailures
import com.waveskein.presentation.FakeFavorites
import com.waveskein.presentation.FakeHiddenStations
import com.waveskein.presentation.FakeHistory
import com.waveskein.presentation.FakePlayer
import com.waveskein.presentation.FakeStations
import com.waveskein.presentation.theme.WaveSkeinTheme
import java.time.Clock
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StationsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val stations = FakeStations(
        listOf(
            Station("a", "Blue Note", "http://a", tags = listOf("jazz")),
            Station("b", "Loud Guitar", "http://b", tags = listOf("rock")),
        ),
    )
    private val hidden = FakeHiddenStations()
    private val player = FakePlayer()

    @Before
    fun setUp() {
        // The system question would cover the screen.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    @Test
    fun stationIsFilteredSavedAndPlayed() {
        showStations()
        composeRule.onNodeWithText("Loud Guitar").assertIsDisplayed()

        composeRule.onNodeWithContentDescription(context.getString(R.string.filter)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.filter_genre_any)).performClick()
        val genre = context.getString(R.string.genre_jazz)
        composeRule.onNode(hasSetTextAction()).performTextInput(genre)
        // The dialog moves together with the keyboard, and a click could miss the button.
        Espresso.closeSoftKeyboard()
        composeRule.onNode(hasText(genre) and isToggleable()).performClick()
        composeRule.onAllNodesWithText(context.getString(R.string.apply)).onLast().performClick()
        composeRule.onNodeWithText(context.getString(R.string.apply)).performClick()
        composeRule.onNodeWithText("Loud Guitar").assertDoesNotExist()

        composeRule.onNodeWithContentDescription(context.getString(R.string.favorite)).performClick().assertIsOn()
        composeRule.onNodeWithText("Blue Note").performClick()
        composeRule.waitForIdle()
        assertEquals("a", player.state.value.stationId)
    }

    @Test
    fun hiddenStationIsNotShown() {
        hidden.hidden.value = HiddenStations(stationIds = setOf("a"))
        showStations()

        composeRule.onNodeWithText("Loud Guitar").assertIsDisplayed()
        composeRule.onNodeWithText("Blue Note").assertDoesNotExist()
    }

    @Test
    fun suggestionIsSearched() {
        var searched: String? = null
        val history = FakeHistory("old query")
        val viewModel = SearchViewModel(stations, history)
        composeRule.setContent {
            WaveSkeinTheme { SearchPanel("", onApply = { searched = it }, onDismiss = {}, viewModel) }
        }
        composeRule.onNodeWithText("old query").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("guit")
        composeRule.onNodeWithText("Loud Guitar").performClick()
        // A small screen has no search button while the keyboard is open.
        composeRule.onNode(hasSetTextAction()).performImeAction()

        composeRule.waitForIdle()
        assertEquals("Loud Guitar", searched)
        assertEquals(listOf("old query", "Loud Guitar"), history.queries.value)
    }

    private fun showStations() {
        val failures = FakeFailures()
        val clock = Clock.systemUTC()
        val viewModel = StationsViewModel(
            loader = StationLoader(stations, failures, hidden, { true }, ErrorReporter(), clock),
            settings = FakeCatalogSettings(),
            favorites = FakeFavorites(),
            stationFailures = failures,
            playStation = PlayStation(player, stations),
            shownStations = ShownStations(),
            clock = clock,
            player = player,
        )
        composeRule.setContent { WaveSkeinTheme { StationsScreen(viewModel = viewModel) } }
    }
}
