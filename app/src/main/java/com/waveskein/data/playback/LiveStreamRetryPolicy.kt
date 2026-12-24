package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo

/**
 * Keeps a station that was already playing in the buffering state for several minutes, so a network
 * change does not stop the foreground service. A station that never started fails quickly.
 */
@OptIn(UnstableApi::class)
class LiveStreamRetryPolicy : DefaultLoadErrorHandlingPolicy() {
    @Volatile
    var hasPlayed = false

    override fun getMinimumLoadableRetryCount(dataType: Int): Int =
        if (hasPlayed) RECONNECT_ATTEMPTS else START_ATTEMPTS

    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorInfo): Long {
        val delay = super.getRetryDelayMsFor(loadErrorInfo)
        return if (hasPlayed && delay != C.TIME_UNSET) delay.coerceAtLeast(MIN_RECONNECT_DELAY_MS) else delay
    }

    private companion object {
        const val START_ATTEMPTS = 2
        const val RECONNECT_ATTEMPTS = 60
        const val MIN_RECONNECT_DELAY_MS = 1_000L
    }
}
