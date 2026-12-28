package com.waveskein.data.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.waveskein.R
import com.waveskein.domain.model.AlertVoice
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber

/**
 * Plays a recording to its end. There is a recording for every language of the app, and no network is needed.
 * The voices are not of real people: they were made with Qwen3-TTS, a model under the Apache 2.0 license.
 */
internal suspend fun Context.say(voice: AlertVoice, announcement: Announcement) {
    val recording = recordingOf(voice, announcement) ?: return
    suspendCancellableCoroutine { continuation ->
        // It sounds as loud as the radio. The radio player already holds the sound of the device for the app.
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val player = MediaPlayer.create(this, recording, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
        if (player == null) {
            Timber.w("Could not open the recording of %s", announcement)
            continuation.resume(Unit)
        } else {
            player.playFor(continuation)
        }
    }
}

private fun MediaPlayer.playFor(continuation: CancellableContinuation<Unit>) {
    setOnCompletionListener {
        release()
        if (continuation.isActive) continuation.resume(Unit)
    }
    setOnErrorListener { _, what, extra ->
        Timber.w("Could not play the recording: %d, %d", what, extra)
        release()
        if (continuation.isActive) continuation.resume(Unit)
        true
    }
    continuation.invokeOnCancellation { release() }
    start()
}

@RawRes
private fun recordingOf(voice: AlertVoice, announcement: Announcement): Int? {
    val isLost = announcement == Announcement.CONNECTION_LOST
    return when (voice) {
        AlertVoice.OFF -> null
        AlertVoice.FEMALE -> if (isLost) R.raw.voice_female_lost else R.raw.voice_female_back
        AlertVoice.MALE -> if (isLost) R.raw.voice_male_lost else R.raw.voice_male_back
    }
}
