package com.waveskein.presentation.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.StationCard
import com.waveskein.presentation.stations.rememberNotificationPermissionRequest

@Composable
fun FavoritesScreen(modifier: Modifier = Modifier, viewModel: FavoritesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()

    // Reading takes a moment, so there is no loading indicator.
    val loaded = state as? FavoritesUiState.Loaded ?: return
    if (loaded.stations.isEmpty()) {
        EmptyFavorites(modifier)
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(loaded.stations, key = { it.id }) { station ->
            StationCard(
                station = station,
                isCurrent = station.id == playback.stationId,
                isFavorite = true,
                isUnavailable = station.id in loaded.unavailableIds,
                onClick = {
                    askForNotifications()
                    viewModel.onPlay(station)
                },
                onFavoriteClick = { viewModel.onFavoriteClick(station) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun EmptyFavorites(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    CenteredMessage(modifier) {
        Icon(painterResource(R.drawable.ic_favorite), contentDescription = null, Modifier.size(48.dp), tint = color)
        Text(stringResource(R.string.favorites_empty), color = color, textAlign = TextAlign.Center)
    }
}
