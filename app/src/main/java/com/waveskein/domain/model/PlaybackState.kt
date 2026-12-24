package com.waveskein.domain.model

data class PlaybackState(
    val stationId: String? = null,
    val stationName: String = "",
    val trackTitle: String? = null,
    val status: Status = Status.IDLE,
) {
    enum class Status { IDLE, BUFFERING, PLAYING, PAUSED, FAILED }
}
