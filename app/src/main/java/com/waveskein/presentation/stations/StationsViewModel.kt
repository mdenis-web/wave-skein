package com.waveskein.presentation.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.unavailableIds
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import com.waveskein.domain.usecase.PlayStation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StationsUiState {
    data object Loading : StationsUiState

    data class Failed(val error: AppError) : StationsUiState

    data class Loaded(
        val stations: List<Station>,
        val unavailableIds: Set<String> = emptySet(),
        val favoriteIds: Set<String> = emptySet(),
    ) : StationsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StationsViewModel @Inject constructor(
    private val repository: StationRepository,
    private val favorites: FavoriteRepository,
    private val stationFailures: StationFailureRepository,
    private val playStation: PlayStation,
    private val network: NetworkMonitor,
    private val errors: ErrorReporter,
    private val clock: Clock,
    player: RadioPlayer,
) : ViewModel() {
    private enum class Trigger { OPEN, TYPING, REFRESH }

    private data class Request(
        val name: String = "",
        val codec: String? = null,
        val attempt: Int = 0,
        val trigger: Trigger = Trigger.OPEN,
    )

    private val request = MutableStateFlow(Request())

    val playback: StateFlow<PlaybackState> = player.state

    private val mutableIsRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = mutableIsRefreshing.asStateFlow()

    private val catalog = request.transformLatest { current ->
        mutableIsRefreshing.value = current.trigger == Trigger.REFRESH
        if (current.trigger == Trigger.TYPING) delay(TYPING_DELAY_MS)
        if (current.trigger != Trigger.REFRESH) emit(whileLoading(current))
        emit(load(current))
        mutableIsRefreshing.value = false
    }

    val stations: StateFlow<StationsUiState> =
        combine(catalog, stationFailures.failures, favorites.favorites) { state, failures, saved ->
            if (state is StationsUiState.Loaded) {
                state.copy(
                    unavailableIds = failures.unavailableIds(clock.instant()),
                    favoriteIds = saved.map { it.id }.toSet(),
                )
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, StationsUiState.Loading)

    fun onNameChange(name: String) = request.update { it.copy(name = name, trigger = Trigger.TYPING) }

    fun onCodecChange(codec: String?) = request.update { it.copy(codec = codec, trigger = Trigger.OPEN) }

    fun onRetry() = request.update { it.copy(attempt = it.attempt + 1, trigger = Trigger.OPEN) }

    /** Unlike [onRetry], keeps the current list on the screen. */
    fun onRefresh() = request.update { it.copy(attempt = it.attempt + 1, trigger = Trigger.REFRESH) }

    fun onPlay(station: Station) {
        viewModelScope.launch { playStation(station) }
    }

    fun onFavoriteClick(station: Station) {
        viewModelScope.launch { favorites.toggle(station) }
    }

    /** The start list opens at once from the saved stations. Other saved lists are incomplete, so they wait. */
    private suspend fun whileLoading(request: Request): StationsUiState {
        val isStartList = request.name.isBlank() && request.codec == null
        val saved = if (isStartList) repository.searchSaved(request.name, request.codec) else emptyList()
        return if (saved.isEmpty()) StationsUiState.Loading else loaded(saved)
    }

    private suspend fun load(request: Request): StationsUiState = repository.search(request.name, request.codec).fold(
        onSuccess = { loaded(it) },
        onFailure = {
            val error = if (network.isOnline()) AppError.DIRECTORY_UNAVAILABLE else AppError.NO_CONNECTION
            val saved = repository.searchSaved(request.name, request.codec)
            if (saved.isEmpty()) {
                StationsUiState.Failed(error)
            } else {
                errors.report(error)
                loaded(saved)
            }
        },
    )

    /** The order is set once per load, so that a row does not jump away right after a tap. */
    private suspend fun loaded(stations: List<Station>): StationsUiState.Loaded {
        val unavailable = stationFailures.failures.first().unavailableIds(clock.instant())
        return StationsUiState.Loaded(stations.sortedBy { it.id in unavailable })
    }

    private companion object {
        const val TYPING_DELAY_MS = 400L
    }
}
