package com.waveskein.presentation.stations

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.components.StationCard
import com.waveskein.presentation.components.StationColumns
import kotlinx.coroutines.flow.first

/** How many cards before the end the next page is requested. */
private const val PRELOAD_CARDS = 20
private const val PLACEHOLDER_COUNT = 24
private const val PULSE_MS = 900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationList(
    state: StationsUiState.Loaded,
    isRefreshing: Boolean,
    currentId: String?,
    actions: StationListActions,
    gridState: LazyGridState,
) {
    if (state.nextPage == NextPage.LOADING) {
        // A refresh starts again from the first page, and the page count may stay the same.
        LaunchedEffect(state.pageCount, isRefreshing) {
            snapshotFlow { gridState.layoutInfo }.first { layout ->
                val last = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
                last >= layout.totalItemsCount - PRELOAD_CARDS
            }
            actions.onNextPage()
        }
    }
    PullToRefreshBox(isRefreshing, actions.onRefresh) {
        LazyVerticalGrid(
            columns = StationColumns,
            state = gridState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(state.stations, key = { it.id }) { station ->
                StationCard(
                    station = station,
                    isCurrent = station.id == currentId,
                    isFavorite = station.id in state.favoriteIds,
                    isUnavailable = station.id in state.unavailableIds,
                    onClick = { actions.onPlay(station) },
                    onFavoriteClick = { actions.onFavoriteClick(station) },
                )
            }
            if (state.nextPage != NextPage.NONE) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    NextPageRow(isFailed = state.nextPage == NextPage.FAILED, onRetry = actions.onNextPage)
                }
            }
        }
    }
}

class StationListActions(
    val onPlay: (Station) -> Unit,
    val onFavoriteClick: (Station) -> Unit,
    val onRefresh: () -> Unit,
    val onNextPage: () -> Unit,
)

@Composable
private fun NextPageRow(isFailed: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
        if (isFailed) {
            TextButton(onRetry) { Text(stringResource(R.string.retry)) }
        } else {
            CircularProgressIndicator(Modifier.size(28.dp))
        }
    }
}

/** Empty cards in place of the list that is loading. */
@Composable
fun LoadingStations(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading)
    val color = MaterialTheme.colorScheme.outlineVariant
    val transition = rememberInfiniteTransition(label = "placeholder")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
        label = "alpha",
    )
    LazyVerticalGrid(
        columns = StationColumns,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize().clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        items(PLACEHOLDER_COUNT) { Placeholder(color, alpha = { alpha }) }
    }
}

@Composable
private fun Placeholder(color: Color, alpha: () -> Float) {
    Surface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp).graphicsLayer { this.alpha = alpha() },
        ) {
            Box(Modifier.size(52.dp).background(color, RoundedCornerShape(12.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(width = 170.dp, height = 14.dp).background(color, CircleShape))
                Box(Modifier.size(width = 110.dp, height = 10.dp).background(color, CircleShape))
            }
        }
    }
}
