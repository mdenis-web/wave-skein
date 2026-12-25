package com.waveskein.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorCategory
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.DisclaimerRepository
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.HiddenStationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [toasts] are listed from the oldest to the newest. */
data class MessagesUiState(val toasts: List<AppError> = emptyList(), val critical: AppError? = null)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val player: RadioPlayer,
    private val network: NetworkMonitor,
    private val favorites: FavoriteRepository,
    private val disclaimer: DisclaimerRepository,
    private val hiddenStations: HiddenStationRepository,
    private val errorLog: ErrorLogRepository,
    private val errors: ErrorReporter,
) : ViewModel() {
    val playback: StateFlow<PlaybackState> = combine(player.state, hiddenStations.hidden) { playback, hidden ->
        playback.copy(station = playback.station?.let(hidden::withoutHiddenLogo))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, player.state.value)

    /** Null until it is known. */
    val isDisclaimerAccepted: StateFlow<Boolean?> =
        disclaimer.isAccepted.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isFavorite: StateFlow<Boolean> = combine(player.state, favorites.favorites) { playback, saved ->
        saved.any { it.id == playback.stationId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    private val mutableMessages = MutableStateFlow(MessagesUiState())
    val messages: StateFlow<MessagesUiState> = mutableMessages.asStateFlow()

    init {
        viewModelScope.launch { errors.errors.collect(::show) }
        viewModelScope.launch {
            player.state
                .map { it.stationId to it.status }
                .distinctUntilChanged()
                .filter { (_, status) -> status == PlaybackState.Status.FAILED }
                .collect { show(if (network.isOnline()) AppError.STATION_UNAVAILABLE else AppError.NO_CONNECTION) }
        }
        viewModelScope.launch {
            combine(player.state, hiddenStations.hidden) { playback, hidden ->
                playback.stationId?.takeIf { it in hidden.stationIds }
            }.distinctUntilChanged().filterNotNull().collect {
                player.stop()
                show(AppError.STATION_HIDDEN)
            }
        }
    }

    /** The app comes to the screen. */
    fun onStart() {
        viewModelScope.launch { hiddenStations.refreshIfOld() }
    }

    fun onDisclaimerAccept() {
        viewModelScope.launch { disclaimer.accept() }
    }

    /** The device has no app that can open a link. */
    fun onLinkFailed() = errors.report(AppError.NO_APP_FOR_LINK)

    fun onTogglePlayback() = player.togglePlayback()

    fun onStop() = player.stop()

    fun onFavoriteClick() {
        val station = player.state.value.station ?: return
        viewModelScope.launch { favorites.toggle(station) }
    }

    fun onDismiss(error: AppError) = mutableMessages.update {
        MessagesUiState(toasts = it.toasts - error, critical = it.critical.takeIf { critical -> critical != error })
    }

    private fun show(error: AppError) {
        val stationId = player.state.value.stationId.takeIf { error == AppError.STATION_UNAVAILABLE }
        viewModelScope.launch { errorLog.add(error.name, stationId) }
        if (error.category == ErrorCategory.CRITICAL) {
            mutableMessages.update { it.copy(critical = error) }
            return
        }
        // The same message is not shown twice at once.
        if (error in mutableMessages.value.toasts) return
        mutableMessages.update { it.copy(toasts = (it.toasts + error).takeLast(MAX_TOASTS)) }
    }

    private companion object {
        const val MAX_TOASTS = 3
    }
}
