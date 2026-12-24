package com.waveskein.domain.player

import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import kotlinx.coroutines.flow.StateFlow

interface RadioPlayer {
    val state: StateFlow<PlaybackState>

    fun play(station: Station)

    fun togglePlayback()

    /** Ends playback and forgets the station. */
    fun stop()
}
