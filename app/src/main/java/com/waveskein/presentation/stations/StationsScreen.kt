package com.waveskein.presentation.stations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.domain.model.Station

private val CODECS = listOf("MP3", "AAC", "AAC+", "OGG", "FLAC")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationsScreen(modifier: Modifier = Modifier, viewModel: StationsViewModel = hiltViewModel()) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()

    Scaffold(
        modifier = modifier,
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        bottomBar = {
            if (playback.stationId != null) PlayerBar(playback, onToggle = viewModel::onTogglePlayback)
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Filters(onNameChange = viewModel::onNameChange, onCodecChange = viewModel::onCodecChange)
            StationsContent(
                state = stations,
                currentId = playback.stationId,
                onPlay = { station ->
                    // Playback starts whatever the answer is: the permission only affects the notification.
                    askForNotifications()
                    viewModel.onPlay(station)
                },
                onRetry = viewModel::onRetry,
            )
        }
    }
}

@Composable
private fun Filters(onNameChange: (String) -> Unit, onCodecChange: (String?) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    OutlinedTextField(
        value = name,
        onValueChange = {
            name = it
            onNameChange(it)
        },
        label = { Text(stringResource(R.string.search_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        items(listOf(null) + CODECS) { codec ->
            FilterChip(
                selected = codec == selected,
                onClick = {
                    selected = codec
                    onCodecChange(codec)
                },
                label = { Text(codec ?: stringResource(R.string.filter_all)) },
            )
        }
    }
}

@Composable
private fun StationsContent(
    state: StationsUiState,
    currentId: String?,
    onPlay: (Station) -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        StationsUiState.Loading -> Message { CircularProgressIndicator() }

        StationsUiState.Failed -> Message {
            Text(stringResource(R.string.stations_error))
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }

        is StationsUiState.Loaded -> if (state.stations.isEmpty()) {
            Message { Text(stringResource(R.string.stations_empty)) }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.stations, key = { it.id }) { station ->
                    StationRow(station, isCurrent = station.id == currentId, onClick = { onPlay(station) })
                }
            }
        }
    }
}

@Composable
private fun Message(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
}

@Composable
private fun StationRow(station: Station, isCurrent: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val details = listOfNotNull(
        station.country.ifEmpty { null },
        station.codec.ifEmpty { null },
        if (station.bitrateKbps > 0) stringResource(R.string.bitrate, station.bitrateKbps) else null,
        if (station.isHls) "HLS" else null,
    ).joinToString(" · ")
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = station.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isCurrent) colors.primary else colors.onSurface,
        )
        Text(
            text = details,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayerBar(playback: PlaybackState, onToggle: () -> Unit) {
    val isActive = playback.status == Status.PLAYING || playback.status == Status.BUFFERING
    val status = when (playback.status) {
        Status.BUFFERING -> stringResource(R.string.status_buffering)
        Status.FAILED -> stringResource(R.string.status_failed)
        Status.PLAYING -> playback.trackTitle ?: stringResource(R.string.status_playing)
        Status.PAUSED, Status.IDLE -> stringResource(R.string.status_paused)
    }
    Surface(tonalElevation = 3.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.navigationBarsPadding().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(playback.stationName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = status,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    painter = painterResource(if (isActive) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = stringResource(if (isActive) R.string.pause else R.string.play),
                )
            }
        }
    }
}
