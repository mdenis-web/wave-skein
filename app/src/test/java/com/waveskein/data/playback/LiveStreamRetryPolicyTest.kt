package com.waveskein.data.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveStreamRetryPolicyTest {
    @Test
    fun `delay doubles up to half a minute`() {
        val seconds = (1..8).map { LiveStreamRetryPolicy.reconnectDelayMs(it) / 1_000 }

        assertEquals(listOf(1L, 2L, 4L, 8L, 16L, 30L, 30L, 30L), seconds)
    }
}
