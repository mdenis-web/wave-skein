package com.waveskein.presentation.favorites

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.presentation.theme.WaveSkeinTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FavoritesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val jazz = Station("a", "Jazz", "http://a")
    private val removed = FavoritesNotice.Removed(listOf(Favorite(Station("b", "Rock", "http://b"), Instant.EPOCH)))

    @Test
    fun removalIsUndoneOnANarrowScreenWithLargeText() {
        var undone: FavoritesNotice? = null
        show(removed, FavoritesActions(onUndo = { undone = it }), fontScale = 2f)

        composeRule.onNodeWithText("Rock").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.undo))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(40.dp)
            .performClick()

        assertEquals(removed, undone)
    }

    @Test
    fun noticeClosesByItself() {
        var closed: FavoritesNotice? = null
        composeRule.mainClock.autoAdvance = false
        show(removed, FavoritesActions(onNoticeDismiss = { closed = it }))

        composeRule.mainClock.advanceTimeBy(9_000)
        assertEquals(null, closed)

        composeRule.mainClock.advanceTimeBy(2_000)
        assertEquals(removed, closed)
    }

    @Test
    fun menuStartsExport() {
        var isStarted = false
        show(notice = null, FavoritesActions(onExport = { isStarted = true }))

        composeRule.onNodeWithContentDescription(context.getString(R.string.favorites_more)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.favorites_export)).performClick()

        composeRule.waitForIdle()
        assertEquals(true, isStarted)
    }

    private fun show(notice: FavoritesNotice?, actions: FavoritesActions, fontScale: Float = 1f) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                WaveSkeinTheme {
                    FavoritesContent(
                        state = FavoritesUiState.Loaded(listOf(jazz)),
                        notice = notice,
                        currentId = null,
                        actions = actions,
                        modifier = Modifier.requiredSize(320.dp, 480.dp),
                    )
                }
            }
        }
    }
}
