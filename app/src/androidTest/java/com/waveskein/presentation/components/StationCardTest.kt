package com.waveskein.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.domain.model.Station
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StationCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val names =
        listOf("Jazz", "A very long name of a radio station ".repeat(4), "إذاعة القرآن الكريم", "ラジオ 🎵", "วิทยุ")

    @Test
    fun cardsHaveTheSameHeight() = checkHeights(fontScale = 1f)

    @Test
    fun cardsWithLargeTextHaveTheSameHeight() = checkHeights(fontScale = 2f)

    private fun checkHeights(fontScale: Float) {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                WaveSkeinTheme {
                    Column(Modifier.width(320.dp)) {
                        names.forEachIndexed { index, name ->
                            StationCard(
                                station = Station("$index", name, "http://a", languages = listOf("english")),
                                isCurrent = index == 0,
                                isFavorite = false,
                                isUnavailable = index % 2 == 1,
                                onClick = {},
                                onFavoriteClick = {},
                                modifier = Modifier.testTag("$index"),
                                isMoving = true,
                            )
                        }
                    }
                }
            }
        }
        val heights = names.indices.map { composeRule.onNodeWithTag("$it").fetchSemanticsNode().size.height }
        assertEquals(heights.toString(), 1, heights.distinct().size)
    }
}
