package com.waveskein.presentation.stations

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.text
import com.waveskein.presentation.components.title
import com.waveskein.presentation.splash.LocalIsCovered

@Composable
fun StationsScreen(modifier: Modifier = Modifier, viewModel: StationsViewModel = hiltViewModel()) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()
    var panel by rememberSaveable { mutableStateOf<StationPanel?>(null) }
    var isBarVisible by rememberSaveable(query) { mutableStateOf(true) }
    val scrollWatcher = remember(query) { ScrollWatcher { isBarVisible = it } }
    val actions = StationListActions(
        onPlay = { station ->
            // Playback starts whatever the answer is: the permission only affects the notification.
            askForNotifications()
            viewModel.onPlay(station)
        },
        onFavoriteClick = viewModel::onFavoriteClick,
        onRefresh = viewModel::onRefresh,
        onNextPage = viewModel::onNextPage,
    )

    Column(modifier.fillMaxSize().nestedScroll(scrollWatcher)) {
        AnimatedVisibility(isBarVisible) { FilterBar(query, onOpen = { panel = it }) }
        // A new query starts from the top of the list.
        if (!LocalIsCovered.current) {
            key(query) {
                StationsContent(
                    stations,
                    isRefreshing,
                    playback.stationId,
                    actions,
                    viewModel::onRetry,
                    viewModel::onReset,
                )
            }
        }
    }

    val close = { panel = null }
    when (panel) {
        StationPanel.SEARCH -> SearchPanel(query.name, onApply = viewModel::onSearch, onDismiss = close)
        StationPanel.FILTER -> FilterPanel(query.filter, onApply = viewModel::onFilterChange, onDismiss = close)
        StationPanel.SORT -> SortPanel(query.sort, onApply = viewModel::onSortChange, onDismiss = close)
        null -> Unit
    }
}

@Composable
private fun StationsContent(
    state: StationsUiState,
    isRefreshing: Boolean,
    currentId: String?,
    actions: StationListActions,
    onRetry: () -> Unit,
    onReset: () -> Unit,
) {
    val gridState = rememberLazyGridState()
    when (state) {
        StationsUiState.Loading -> LoadingStations()

        is StationsUiState.Failed -> CenteredMessage {
            Text(stringResource(state.error.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(state.error.text), textAlign = TextAlign.Center)
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }

        is StationsUiState.Loaded -> when {
            state.stations.isNotEmpty() -> StationList(state, isRefreshing, currentId, actions, gridState)

            state.nextPage == NextPage.LOADING -> {
                // Nothing on this page matched the filter, but the next one may have it.
                LaunchedEffect(state.pageCount) { actions.onNextPage() }
                LoadingStations()
            }

            else -> CenteredMessage {
                Text(stringResource(R.string.stations_empty))
                Button(onClick = onReset) { Text(stringResource(R.string.stations_reset)) }
            }
        }
    }
}

/** Reports false when the list moves down and true when it moves up. */
private class ScrollWatcher(private val onDirection: (isUp: Boolean) -> Unit) : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        when {
            consumed.y < 0f -> onDirection(false)
            consumed.y > 0f || available.y > 0f -> onDirection(true)
        }
        return Offset.Zero
    }
}
