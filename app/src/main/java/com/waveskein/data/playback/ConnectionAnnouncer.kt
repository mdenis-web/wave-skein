package com.waveskein.data.playback

import com.waveskein.domain.model.AlertVoice
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** [IDLE] also means that the user paused the radio, or another app, such as a phone call, took the sound. */
internal enum class RadioSound { IDLE, WAITING, PLAYING }

internal enum class Announcement { CONNECTION_LOST, CONNECTION_BACK }

/**
 * Tells by voice that the radio fell silent because of the internet, and then that it is back.
 * The radio is muted from the first phrase to the end of the last one, so they never sound together.
 */
internal class ConnectionAnnouncer(
    private val scope: CoroutineScope,
    private val isOnline: () -> Boolean,
    private val voice: suspend () -> AlertVoice,
    private val say: suspend (AlertVoice, Announcement) -> Unit,
    private val setMuted: (Boolean) -> Unit,
    private val clock: TimeSource = TimeSource.Monotonic,
) {
    private val sound = MutableStateFlow(RadioSound.IDLE)
    private var stationId: String? = null
    private var hasPlayed = false
    private var lastAlert: TimeMark? = null
    private var alert: Job? = null

    fun onRadioChange(stationId: String?, sound: RadioSound) {
        if (stationId != this.stationId || sound == RadioSound.IDLE) {
            alert?.cancel()
            hasPlayed = false
        }
        this.stationId = stationId
        this.sound.value = sound
        if (sound == RadioSound.PLAYING) hasPlayed = true
        // A station that has not started yet is not an interruption.
        if (sound == RadioSound.WAITING && hasPlayed && alert?.isActive != true) {
            alert = scope.launch { announceLoss() }
        }
    }

    private suspend fun announceLoss() {
        if (!isSilentOffline() || isRepeated() || voice() == AlertVoice.OFF) return
        lastAlert = clock.markNow()
        setMuted(true)
        try {
            announce(Announcement.CONNECTION_LOST)
            // When the radio is back already, it speaks for itself.
            if (sound.value != RadioSound.PLAYING) {
                sound.first { it == RadioSound.PLAYING }
                announce(Announcement.CONNECTION_BACK)
            }
        } finally {
            setMuted(false)
        }
    }

    /** Waits until it is clear whether the radio comes back by itself or the device is offline. */
    private suspend fun isSilentOffline(): Boolean {
        do {
            delay(CHECK_INTERVAL)
            if (sound.value == RadioSound.PLAYING) return false
        } while (isOnline())
        return true
    }

    private fun isRepeated(): Boolean = lastAlert?.let { it.elapsedNow() < QUIET_TIME } ?: false

    private suspend fun announce(announcement: Announcement) {
        // The voice may have been changed or turned off since the last phrase.
        val voice = voice()
        if (voice == AlertVoice.OFF) return
        // The radio must not stay muted if the recording never ends.
        withTimeoutOrNull(MAX_PHRASE) { say(voice, announcement) }
    }

    private companion object {
        val CHECK_INTERVAL = 1.5.seconds
        val QUIET_TIME = 3.minutes
        val MAX_PHRASE = 6.seconds
    }
}
