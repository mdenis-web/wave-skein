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
        return if (hasPlayed && delay != C.TIME_UNSET) reconnectDelayMs(loadErrorInfo.errorCount) else delay
    }

    internal companion object {
        private const val START_ATTEMPTS = 2
        private const val FIRST_DELAY_MS = 1_000L
        private const val MAX_DELAY_MS = 30_000L
        private const val MAX_DOUBLINGS = 5

        /** With the growing delay it is about four minutes. */
        const val RECONNECT_ATTEMPTS = 12

        /** 1, 2, 4 seconds and so on. The first [attempt] is 1. */
        fun reconnectDelayMs(attempt: Int): Long =
            (FIRST_DELAY_MS shl (attempt - 1).coerceIn(0, MAX_DOUBLINGS)).coerceAtMost(MAX_DELAY_MS)
    }
}
