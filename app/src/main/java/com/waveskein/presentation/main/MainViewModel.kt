package com.waveskein.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorCategory
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [toasts] are listed from the oldest to the newest. */
data class MessagesUiState(val toasts: List<AppError> = emptyList(), val critical: AppError? = null)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val player: RadioPlayer,
    private val network: NetworkMonitor,
    errors: ErrorReporter,
) : ViewModel() {
    val playback: StateFlow<PlaybackState> = player.state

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
    }

    fun onTogglePlayback() = player.togglePlayback()

    fun onDismiss(error: AppError) = mutableMessages.update {
        MessagesUiState(toasts = it.toasts - error, critical = it.critical.takeIf { critical -> critical != error })
    }

    private fun show(error: AppError) {
        if (error.category == ErrorCategory.CRITICAL) {
            mutableMessages.update { it.copy(critical = error) }
            return
        }
        // The same message is not shown twice at once.
        if (error in mutableMessages.value.toasts) return
        mutableMessages.update { it.copy(toasts = (it.toasts + error).takeLast(MAX_TOASTS)) }
        viewModelScope.launch {
            delay(if (error.category == ErrorCategory.INFO) INFO_DURATION_MS else ERROR_DURATION_MS)
            onDismiss(error)
        }
    }

    private companion object {
        const val MAX_TOASTS = 3
        const val INFO_DURATION_MS = 4_000L
        const val ERROR_DURATION_MS = 6_000L
    }
}
