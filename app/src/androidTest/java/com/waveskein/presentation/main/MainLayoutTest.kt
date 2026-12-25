package com.waveskein.presentation.main

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.stations.StationList
import com.waveskein.presentation.stations.StationListActions
import com.waveskein.presentation.stations.StationsUiState
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val radio = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.nav_radio)

    @Test
    fun phoneHasTheMenuAtTheBottomAndOneColumn() {
        show(width = 360.dp, height = 800.dp)

        composeRule.onNodeWithContentDescription("WaveSkein").assertIsDisplayed()
        assertTrue(top(radio) > top("player"))
        assertTrue(top("Second") > top("First"))
        assertEquals(left("First"), left("Second"))
    }

    @Test
    fun tabletHasTheMenuAtTheSideAndSeveralColumns() {
        show(width = 800.dp, height = 1200.dp)

        composeRule.onNodeWithContentDescription("WaveSkein").assertIsDisplayed()
        assertTrue(left(radio) < left("First"))
        assertEquals(top("First"), top("Second"))
        assertTrue(left("Second") > left("First"))
    }

    @Test
    fun lowScreenHasNoHeader() {
        show(width = 800.dp, height = 360.dp)

        composeRule.onNodeWithContentDescription("WaveSkein").assertDoesNotExist()
        assertTrue(left(radio) < left("First"))
        composeRule.onNodeWithText("player").assertIsDisplayed()
    }

    private fun top(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun left(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().left

    private fun show(width: Dp, height: Dp) = composeRule.setContent {
        val window = object : WindowInfo {
            override val isWindowFocused = true
            override val containerDpSize = DpSize(width, height)
        }
        // The forced size changes only the space for the layout, not the window size that the app asks for.
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(width, height))) {
            CompositionLocalProvider(LocalWindowInfo provides window) {
                WaveSkeinTheme {
                    MainLayout(currentRoute = Tab.RADIO.route, onSelect = {}, player = { Text("player") }) {
                        StationList(
                            state = StationsUiState.Loaded(
                                listOf(Station("a", "First", "http://a"), Station("b", "Second", "http://b")),
                            ),
                            isRefreshing = false,
                            currentId = null,
                            actions = StationListActions({}, {}, {}, {}),
                            gridState = rememberLazyGridState(),
                        )
                    }
                }
            }
        }
    }
}
