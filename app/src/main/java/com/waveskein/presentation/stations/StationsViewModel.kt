package com.waveskein.presentation.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StationsUiState {
    data object Loading : StationsUiState

    data class Failed(val error: AppError) : StationsUiState

    data class Loaded(val stations: List<Station>, val unavailableIds: Set<String> = emptySet()) : StationsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StationsViewModel @Inject constructor(
    private val repository: StationRepository,
    private val player: RadioPlayer,
    private val stationFailures: StationFailureRepository,
    private val network: NetworkMonitor,
    private val clock: Clock,
) : ViewModel() {
    private data class Request(
        val name: String = "",
        val codec: String? = null,
        val attempt: Int = 0,
        val isTyping: Boolean = false,
    )

    private val request = MutableStateFlow(Request())

    val playback: StateFlow<PlaybackState> = player.state

    private val catalog = request.transformLatest { current ->
        if (current.isTyping) delay(TYPING_DELAY_MS)
        emit(StationsUiState.Loading)
        emit(load(current))
    }

    val stations: StateFlow<StationsUiState> = combine(catalog, stationFailures.failures) { state, failures ->
        if (state is StationsUiState.Loaded) state.copy(unavailableIds = failures.unavailableIds()) else state
    }.stateIn(viewModelScope, SharingStarted.Lazily, StationsUiState.Loading)

    fun onNameChange(name: String) = request.update { it.copy(name = name, isTyping = true) }

    fun onCodecChange(codec: String?) = request.update { it.copy(codec = codec, isTyping = false) }

    fun onRetry() = request.update { it.copy(attempt = it.attempt + 1, isTyping = false) }

    fun onPlay(station: Station) {
        player.play(station)
        viewModelScope.launch { repository.reportClick(station.id) }
    }

    private suspend fun load(request: Request): StationsUiState = repository.search(request.name, request.codec).fold(
        onSuccess = { found ->
            // The order is set once per load, so that a row does not jump away right after a tap.
            val unavailable = stationFailures.failures.first().unavailableIds()
            StationsUiState.Loaded(found.sortedBy { it.id in unavailable })
        },
        onFailure = {
            StationsUiState.Failed(if (network.isOnline()) AppError.DIRECTORY_UNAVAILABLE else AppError.NO_CONNECTION)
        },
    )

    private fun Map<String, StationFailure>.unavailableIds(): Set<String> {
        val now = clock.instant()
        return filterValues { it.isUnavailable(now) }.keys
    }

    private companion object {
        const val TYPING_DELAY_MS = 400L
    }
}
