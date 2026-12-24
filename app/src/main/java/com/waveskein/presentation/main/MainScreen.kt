package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
import com.waveskein.presentation.components.LogoLockup
import com.waveskein.presentation.components.Toast
import com.waveskein.presentation.favorites.FavoritesScreen
import com.waveskein.presentation.settings.SettingsScreen
import com.waveskein.presentation.stations.StationsScreen
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.delay

private const val INFO_DURATION_MS = 4_000L
private const val ERROR_DURATION_MS = 6_000L

/** Messages wait while [isCovered] by the splash screen, otherwise they would close unseen. */
@Composable
fun MainScreen(isCovered: Boolean, modifier: Modifier = Modifier, viewModel: MainViewModel = hiltViewModel()) {
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        // Blur works on Android 12 and newer, older versions only dim the screen.
        Column(if (messages.critical != null) Modifier.blur(8.dp) else Modifier) {
            AppBar()
            Box(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                TabHost(navController)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    if (!isCovered) {
                        messages.toasts.forEach { error ->
                            key(error) { TimedToast(error, onDismiss = { viewModel.onDismiss(error) }) }
                        }
                    }
                }
            }
            if (playback.stationId != null) PlayerBar(playback, onToggle = viewModel::onTogglePlayback)
            BottomNav(currentRoute, onSelect = navController::openTab)
        }
    }
    if (!isCovered) {
        messages.critical?.let { error -> CriticalDialog(error, onDismiss = { viewModel.onDismiss(error) }) }
    }
}

@Composable
private fun TimedToast(error: AppError, onDismiss: () -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(error) {
        delay(if (error.category == ErrorCategory.INFO) INFO_DURATION_MS else ERROR_DURATION_MS)
        dismiss()
    }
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
