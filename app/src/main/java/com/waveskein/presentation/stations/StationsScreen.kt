package com.waveskein.presentation.stations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.StationCard
import com.waveskein.presentation.components.text
import com.waveskein.presentation.components.title
import com.waveskein.presentation.theme.WaveSkeinTheme

private val CODECS = listOf("MP3", "AAC", "AAC+", "OGG", "FLAC")
private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun StationsScreen(modifier: Modifier = Modifier, viewModel: StationsViewModel = hiltViewModel()) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()

    Column(modifier.fillMaxSize()) {
        Filters(onNameChange = viewModel::onNameChange, onCodecChange = viewModel::onCodecChange)
        StationsContent(
            state = stations,
            isRefreshing = isRefreshing,
            currentId = playback.stationId,
            onPlay = { station ->
                // Playback starts whatever the answer is: the permission only affects the notification.
                askForNotifications()
                viewModel.onPlay(station)
            },
            onFavoriteClick = viewModel::onFavoriteClick,
            onRetry = viewModel::onRetry,
            onRefresh = viewModel::onRefresh,
        )
    }
}

@Composable
private fun Filters(onNameChange: (String) -> Unit, onCodecChange: (String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val colors = WaveSkeinTheme.colors
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    OutlinedTextField(
        value = name,
        onValueChange = {
            name = it
            onNameChange(it)
        },
        label = { Text(stringResource(R.string.search_hint)) },
        singleLine = true,
        shape = FieldShape,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, end = 12.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        items(listOf(null) + CODECS) { codec ->
            FilterChip(
                selected = codec == selected,
                onClick = {
                    selected = codec
                    onCodecChange(codec)
                },
                label = { Text(codec ?: stringResource(R.string.filter_all)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.chipActiveBackground,
                    selectedLabelColor = colors.chipActiveText,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = codec == selected,
                    selectedBorderColor = colors.chipActiveBorder,
                    selectedBorderWidth = 1.dp,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationsContent(
    state: StationsUiState,
    isRefreshing: Boolean,
    currentId: String?,
    onPlay: (Station) -> Unit,
    onFavoriteClick: (Station) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
) {
    when (state) {
        StationsUiState.Loading -> CenteredMessage { CircularProgressIndicator() }

        is StationsUiState.Failed -> CenteredMessage {
            Text(stringResource(state.error.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(state.error.text), textAlign = TextAlign.Center)
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }

        is StationsUiState.Loaded -> if (state.stations.isEmpty()) {
            CenteredMessage { Text(stringResource(R.string.stations_empty)) }
        } else {
            PullToRefreshBox(isRefreshing, onRefresh) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.stations, key = { it.id }) { station ->
                        StationCard(
                            station = station,
                            isCurrent = station.id == currentId,
                            isFavorite = station.id in state.favoriteIds,
                            isUnavailable = station.id in state.unavailableIds,
                            onClick = { onPlay(station) },
                            onFavoriteClick = { onFavoriteClick(station) },
                        )
                    }
                }
            }
        }
    }
}
