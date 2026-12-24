package com.waveskein.presentation.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.unavailableIds
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.usecase.PlayStation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState

    data class Loaded(val stations: List<Station>, val unavailableIds: Set<String>) : FavoritesUiState
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favorites: FavoriteRepository,
    private val playStation: PlayStation,
    player: RadioPlayer,
    stationFailures: StationFailureRepository,
    clock: Clock,
) : ViewModel() {
    val playback: StateFlow<PlaybackState> = player.state

    val state: StateFlow<FavoritesUiState> = combine(favorites.favorites, stationFailures.failures) { saved, failures ->
        FavoritesUiState.Loaded(saved, failures.unavailableIds(clock.instant()))
    }.stateIn(viewModelScope, SharingStarted.Lazily, FavoritesUiState.Loading)

    fun onPlay(station: Station) {
        viewModelScope.launch { playStation(station) }
    }

    fun onFavoriteClick(station: Station) {
        viewModelScope.launch { favorites.toggle(station) }
    }
}
