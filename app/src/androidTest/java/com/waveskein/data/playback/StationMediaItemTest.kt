package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaLibraryInfo.INTERFACE_VERSION
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.domain.model.Station
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class StationMediaItemTest {
    private val station = Station(
        id = "a",
        name = "Jazz",
        streamUrl = "http://a/stream",
        faviconUrl = "http://a/logo.png",
        country = "Germany",
        countryCode = "DE",
        languages = listOf("german", "english"),
        tags = listOf("jazz"),
        codec = "MP3",
        bitrateKbps = 128,
        isHls = true,
        clickCount = 7,
    )

    @Test
    fun stationSurvivesTheWayToTheServiceAndBack() {
        val sent = station.toMediaItem().sendToOtherProcess()
        val played = sent.toPlayable().withTrackTitle("Artist - Song")

        assertEquals(station, played.sendToOtherProcess().toStation())
    }

    private fun MediaItem.sendToOtherProcess(): MediaItem =
        MediaItem.fromBundle(toBundle(INTERFACE_VERSION), INTERFACE_VERSION)
}
