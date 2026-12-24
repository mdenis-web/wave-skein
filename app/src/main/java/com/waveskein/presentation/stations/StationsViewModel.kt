package com.waveskein.presentation.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.StationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StationsUiState {
    data object Loading : StationsUiState

    data object Failed : StationsUiState

    data class Loaded(val stations: List<Station>) : StationsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StationsViewModel @Inject constructor(
    private val repository: StationRepository,
    private val player: RadioPlayer,
) : ViewModel() {
    private data class Request(
        val name: String = "",
        val codec: String? = null,
        val attempt: Int = 0,
        val isTyping: Boolean = false,
    )

    private val request = MutableStateFlow(Request())

    val playback: StateFlow<PlaybackState> = player.state

    val stations: StateFlow<StationsUiState> = request
        .transformLatest { current ->
            if (current.isTyping) delay(TYPING_DELAY_MS)
            emit(StationsUiState.Loading)
            val result = repository.search(current.name, current.codec)
            emit(result.fold({ StationsUiState.Loaded(it) }, { StationsUiState.Failed }))
        }.stateIn(viewModelScope, SharingStarted.Lazily, StationsUiState.Loading)

    fun onNameChange(name: String) = request.update { it.copy(name = name, isTyping = true) }

    fun onCodecChange(codec: String?) = request.update { it.copy(codec = codec, isTyping = false) }

    fun onRetry() = request.update { it.copy(attempt = it.attempt + 1, isTyping = false) }

    fun onPlay(station: Station) {
        player.play(station)
        viewModelScope.launch { repository.reportClick(station.id) }
    }

    fun onTogglePlayback() = player.togglePlayback()

    private companion object {
        const val TYPING_DELAY_MS = 400L
    }
}
