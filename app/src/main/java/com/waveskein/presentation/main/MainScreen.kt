package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorCategory
import com.waveskein.presentation.components.CriticalDialog
import com.waveskein.presentation.components.DismissAfter
import com.waveskein.presentation.components.LogoLockup
import com.waveskein.presentation.components.Toast
import com.waveskein.presentation.components.isCrampedScreen
import com.waveskein.presentation.components.isLowScreen
import com.waveskein.presentation.components.isWideScreen
import com.waveskein.presentation.disclaimer.DisclaimerDialog
import com.waveskein.presentation.favorites.FavoritesScreen
import com.waveskein.presentation.report.CrashOffer
import com.waveskein.presentation.settings.SettingsScreen
import com.waveskein.presentation.stations.StationsScreen
import com.waveskein.presentation.theme.WaveSkeinTheme

private const val INFO_DURATION_MS = 4_000L
private const val ERROR_DURATION_MS = 6_000L
private val MAX_TOAST_WIDTH = 560.dp

/** Messages wait while [isCovered] by the splash screen, otherwise they would close unseen. */
@Composable
fun MainScreen(isCovered: Boolean, modifier: Modifier = Modifier, viewModel: MainViewModel = hiltViewModel()) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    var isPlayerOpen by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val isDisclaimerAccepted by viewModel.isDisclaimerAccepted.collectAsStateWithLifecycle()
    val isReady = !isCovered && isDisclaimerAccepted == true
    val toasts = if (isReady) messages.toasts else emptyList()
    LifecycleStartEffect(Unit) {
        viewModel.onStart()
        onStopOrDispose {}
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        // Blur works on Android 12 and newer, older versions only dim the screen.
        val blur = if (messages.critical != null || isDisclaimerAccepted == false) Modifier.blur(8.dp) else Modifier
        MainLayout(
            currentRoute = currentRoute,
            onSelect = navController::openTab,
            player = { Player(viewModel, isPlayerOpen, onOpenChange = { isPlayerOpen = it }) },
            modifier = blur,
        ) { TabContent(navController, toasts, viewModel::onDismiss) }
    }
    if (!isCovered && isDisclaimerAccepted == false) {
        DisclaimerDialog(onAccept = viewModel::onDisclaimerAccept, onLinkFailed = viewModel::onLinkFailed)
    }
    if (isReady) {
        CrashOffer()
        messages.critical?.let { error -> CriticalDialog(error, onDismiss = { viewModel.onDismiss(error) }) }
    }
}

/** The menu is at the side when the window is wide, or too low for a menu at the bottom. */
@Composable
internal fun MainLayout(
    currentRoute: String?,
    onSelect: (Tab) -> Unit,
    player: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val hasSideNav = isLowScreen() || isWideScreen()
    val hasHeader = !isCrampedScreen()
    // The header and the bottom menu take their insets themselves.
    val top = if (hasHeader) WindowInsets(0) else WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val bottom = if (hasSideNav) WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom) else WindowInsets(0)
    val start = if (hasSideNav) WindowInsets.safeDrawing.only(WindowInsetsSides.Start) else WindowInsets(0)
    Row(modifier) {
        if (hasSideNav) SideNav(currentRoute, onSelect)
        Column(Modifier.consumeWindowInsets(start).windowInsetsPadding(top).windowInsetsPadding(bottom)) {
            if (hasHeader) AppBar()
            Box(Modifier.weight(1f)) { content() }
            player()
            if (!hasSideNav) BottomNav(currentRoute, onSelect)
        }
    }
}

/** The small player, and the full one over it. Nothing is shown until a station is selected. */
@Composable
private fun Player(viewModel: MainViewModel, isOpen: Boolean, onOpenChange: (Boolean) -> Unit) {
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val station = playback.station
    if (station == null) {
        // The next station must not open the full player by itself.
        LaunchedEffect(Unit) { onOpenChange(false) }
        return
    }
    val actions = PlayerActions(viewModel::onTogglePlayback, viewModel::onStop, viewModel::onFavoriteClick)
    PlayerBar(station, playback, actions, onOpen = { onOpenChange(true) }, isCovered = isOpen)
    if (isOpen) PlayerPanel(station, playback, isFavorite, actions, onDismiss = { onOpenChange(false) })
}

@Composable
private fun TabContent(
    navController: NavHostController,
    toasts: List<AppError>,
    onDismiss: (AppError) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        TabHost(navController)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = MAX_TOAST_WIDTH),
        ) {
            toasts.forEach { error -> key(error) { TimedToast(error, onDismiss = { onDismiss(error) }) } }
        }
    }
}

@Composable
private fun TimedToast(error: AppError, onDismiss: () -> Unit) {
    DismissAfter(
        message = error,
        timeMs = if (error.category == ErrorCategory.INFO) INFO_DURATION_MS else ERROR_DURATION_MS,
        onDismiss = onDismiss,
    )
    Toast(error, onDismiss)
}

@Composable
private fun AppBar() {
    Column(Modifier.fillMaxWidth().background(WaveSkeinTheme.colors.chromeBackground)) {
        LogoLockup(
            Modifier
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
        HorizontalDivider()
    }
}

@Composable
private fun TabHost(navController: NavHostController) {
    NavHost(navController, startDestination = Tab.RADIO.route, modifier = Modifier.fillMaxSize()) {
        composable(Tab.FAVORITES.route) { FavoritesScreen() }
        composable(Tab.RADIO.route) { StationsScreen() }
        composable(Tab.SETTINGS.route) { SettingsScreen() }
    }
}

private fun NavHostController.openTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
