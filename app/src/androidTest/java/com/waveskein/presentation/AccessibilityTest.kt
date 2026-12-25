package com.waveskein.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResultUtils.matchesCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.ErrorRecord
import com.waveskein.presentation.components.CriticalDialog
import com.waveskein.presentation.components.Toast
import com.waveskein.presentation.disclaimer.DisclaimerDialog
import com.waveskein.presentation.favorites.FavoritesActions
import com.waveskein.presentation.favorites.FavoritesContent
import com.waveskein.presentation.favorites.FavoritesNotice
import com.waveskein.presentation.favorites.FavoritesUiState
import com.waveskein.presentation.licenses.LicensesDialog
import com.waveskein.presentation.main.MainLayout
import com.waveskein.presentation.main.PlayerActions
import com.waveskein.presentation.main.PlayerBar
import com.waveskein.presentation.main.PlayerPanel
import com.waveskein.presentation.main.Tab
import com.waveskein.presentation.settings.ClearCacheDialog
import com.waveskein.presentation.settings.SettingsScreen
import com.waveskein.presentation.settings.SettingsViewModel
import com.waveskein.presentation.stations.FilterBar
import com.waveskein.presentation.stations.FilterPanel
import com.waveskein.presentation.stations.NextPage
import com.waveskein.presentation.stations.SearchPanel
import com.waveskein.presentation.stations.SearchViewModel
import com.waveskein.presentation.stations.SortPanel
import com.waveskein.presentation.stations.StationList
import com.waveskein.presentation.stations.StationListActions
import com.waveskein.presentation.stations.StationsUiState
import com.waveskein.presentation.theme.WaveSkeinTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Names, sizes of touch targets and contrast, checked by the Accessibility Test Framework.
 * On a screen with a low density the text is blurred, and its contrast looks too low.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class AccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val jazz = Station("a", "Jazz", "http://a", languages = listOf("english"), tags = listOf("jazz"))
    private val rock = Station("b", "Rock", "http://b", bitrateKbps = 128)
    private val playing = PlaybackState(jazz, status = Status.PLAYING)
    private val playerActions = PlayerActions({}, {}, {})

    @Test
    fun catalogLight() = check(isDark = false) { Catalog() }

    @Test
    fun catalogDark() = check(isDark = true) { Catalog() }

    @Test
    fun catalogWithLargeText() = check(isDark = false, fontScale = 2f) { Catalog() }

    @Test
    fun favorites() = check(isDark = true) {
        FavoritesContent(
            state = FavoritesUiState.Loaded(listOf(jazz)),
            notice = FavoritesNotice.Removed(listOf(Favorite(rock, Instant.EPOCH))),
            currentId = "a",
            actions = FavoritesActions(),
        )
    }

    @Test
    fun filter() = check(isDark = false) {
        FilterPanel(StationFilter(languages = setOf("english")), onApply = {}, onDismiss = {})
    }

    @Test
    fun sort() = check(isDark = true) { SortPanel(StationSort.RANDOM, onApply = {}, onDismiss = {}) }

    @Test
    fun suggestions() = checkSearch()

    @Test
    fun recentQueries() {
        checkSearch()
        // The search button stays enabled, because an empty text cancels the search.
        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNodeWithText("blues").assertIsDisplayed()
        checkLastWindow()
    }

    @Test
    fun player() = check(isDark = true) { PlayerPanel(jazz, playing, isFavorite = true, playerActions, onDismiss = {}) }

    @Test
    fun failedPlayer() = check(isDark = false) {
        PlayerPanel(jazz, playing.copy(status = Status.FAILED), isFavorite = false, playerActions, onDismiss = {})
    }

    @Test
    fun settingsLight() = checkSettings(isDark = false)

    @Test
    fun settingsDark() = checkSettings(isDark = true)

    @Test
    fun clearCache() = checkDialog(isDark = true) { ClearCacheDialog(isOnline = false, onConfirm = {}, onDismiss = {}) }

    @Test
    fun disclaimer() = check(isDark = false) { DisclaimerDialog(onAccept = {}, onLinkFailed = {}) }

    @Test
    fun licenses() = check(isDark = true) { LicensesDialog(onClose = {}) }

    @Test
    fun message() = check(isDark = false) { Toast(AppError.STATION_UNAVAILABLE, onDismiss = {}) }

    @Test
    fun criticalError() = checkDialog(isDark = true) { CriticalDialog(AppError.PLAYER_UNAVAILABLE, onDismiss = {}) }

    @Composable
    private fun Catalog() = MainLayout(
        currentRoute = Tab.RADIO.route,
        onSelect = {},
        player = { PlayerBar(jazz, playing, playerActions, onOpen = {}) },
    ) {
        Column {
            FilterBar(StationQuery(name = "a", filter = StationFilter(genres = setOf("jazz"))), onOpen = {})
            StationList(
                state = StationsUiState.Loaded(
                    listOf(jazz, rock),
                    nextPage = NextPage.FAILED,
                    unavailableIds = setOf("b"),
                    favoriteIds = setOf("b"),
                ),
                isRefreshing = false,
                currentId = "a",
                actions = StationListActions({}, {}, {}, {}),
                gridState = rememberLazyGridState(),
            )
        }
    }

    private fun checkSearch() {
        val viewModel = SearchViewModel(FakeStations(listOf(jazz)), FakeHistory("blues"))
        check(isDark = false) { SearchPanel("jazz", onApply = {}, onDismiss = {}, viewModel) }
    }

    private fun checkSettings(isDark: Boolean) {
        val viewModel = SettingsViewModel(
            appearance = NoAppearance,
            cache = NoCache,
            history = FakeHistory("jazz"),
            errorLog = NoErrors,
            network = { true },
            errors = ErrorReporter(),
        )
        check(isDark) { SettingsScreen(viewModel = viewModel) }
    }

    /** The framework cannot measure the contrast in a window smaller than the screen. `ContrastTest` checks the colors. */
    private fun checkDialog(isDark: Boolean, content: @Composable () -> Unit) =
        check(isDark, hasContrastCheck = false, content = content)

    private fun check(
        isDark: Boolean,
        fontScale: Float = 1f,
        hasContrastCheck: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // Low contrast and small touch targets are only warnings by default.
        val validator = AccessibilityValidator().setThrowExceptionFor(AccessibilityCheckResultType.WARNING)
        if (!hasContrastCheck) validator.setSuppressingResultMatcher(matchesCheck(TextContrastCheck::class.java))
        composeRule.enableAccessibilityChecks(validator)
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                WaveSkeinTheme(isDark) {
                    // The app never draws text under the system buttons, and their background would spoil the contrast.
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.safeDrawingPadding(),
                        content = content,
                    )
                }
            }
        }
        checkLastWindow()
    }

    /** A panel or a dialog is the last window. */
    private fun checkLastWindow() {
        composeRule.onAllNodes(isRoot()).onLast().tryPerformAccessibilityChecks()
    }
}

private object NoAppearance : AppearanceRepository {
    override val theme = MutableStateFlow(AppTheme.SYSTEM)

    override fun setTheme(theme: AppTheme) = Unit

    override fun language() = AppLanguage.SYSTEM

    override fun setLanguage(language: AppLanguage) = Unit
}

private object NoCache : CacheRepository {
    override suspend fun sizeBytes() = 100L

    override suspend fun clear() = Unit
}

private object NoErrors : ErrorLogRepository {
    override suspend fun getAll() = emptyList<ErrorRecord>()

    override suspend fun add(type: String, stationId: String?) = Unit
}
