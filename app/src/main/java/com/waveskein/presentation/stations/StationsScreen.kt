package com.waveskein.presentation.stations

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.text
import com.waveskein.presentation.components.title
import com.waveskein.presentation.theme.WaveSkeinTheme

private val CODECS = listOf("MP3", "AAC", "AAC+", "OGG", "FLAC")
private val CardShape = RoundedCornerShape(16.dp)
private val CoverShape = RoundedCornerShape(12.dp)

@Composable
fun StationsScreen(modifier: Modifier = Modifier, viewModel: StationsViewModel = hiltViewModel()) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()

    Column(modifier.fillMaxSize()) {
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
        shape = CoverShape,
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

@Composable
private fun StationsContent(
    state: StationsUiState,
    currentId: String?,
    onPlay: (Station) -> Unit,
    onRetry: () -> Unit,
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
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.stations, key = { it.id }) { station ->
                    StationCard(
                        station = station,
                        isCurrent = station.id == currentId,
                        isUnavailable = station.id in state.unavailableIds,
                        onClick = { onPlay(station) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StationCard(station: Station, isCurrent: Boolean, isUnavailable: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val details = listOfNotNull(
        station.country.ifEmpty { null },
        station.codec.ifEmpty { null },
        if (station.bitrateKbps > 0) stringResource(R.string.bitrate, station.bitrateKbps) else null,
        if (station.isHls) "HLS" else null,
    ).joinToString(" · ")
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = scheme.surface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) scheme.primary else scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp),
        ) {
            Cover(station.name)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = details,
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isUnavailable) {
                Text(
                    text = stringResource(R.string.station_unavailable),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.error,
                )
            }
        }
    }
}

/** The first letter on a gradient. Station pictures are not loaded yet. */
@Composable
private fun Cover(name: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .background(Brush.linearGradient(WaveSkeinTheme.colors.gradient), CoverShape)
            .clearAndSetSemantics {},
    ) {
        Text(
            text = name.firstOrNull(Char::isLetterOrDigit)?.uppercase().orEmpty(),
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
