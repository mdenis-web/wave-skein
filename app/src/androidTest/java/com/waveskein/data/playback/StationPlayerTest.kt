package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class StationPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun singleStationCanAlwaysBeSwitched() = instrumentation.runOnMainSync {
        val switches = mutableListOf<Boolean>()
        val player = StationPlayer(ExoPlayer.Builder(instrumentation.targetContext).build(), switches::add)
        player.setMediaItem(MediaItem.fromUri("http://localhost/stream"))

        assertTrue(player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS))
        player.seekToNext()
        player.seekToPrevious()
        player.release()

        assertEquals(listOf(true, false), switches)
    }
}
