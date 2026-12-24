package com.waveskein.domain.model

/** [station] is null when nothing is selected. */
data class PlaybackState(
    val station: Station? = null,
    val trackTitle: String? = null,
    val status: Status = Status.IDLE,
) {
    val stationId: String? get() = station?.id

    enum class Status { IDLE, BUFFERING, PLAYING, PAUSED, FAILED }
}
