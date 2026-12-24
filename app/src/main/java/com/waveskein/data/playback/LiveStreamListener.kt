package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.icy.IcyInfo
import timber.log.Timber

/** Error codes of the source, its format and its decoder. Other errors are not caused by the station. */
private val STATION_ERRORS =
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED..PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED

/** Keeps the player on the live moment: shows track titles, reconnects, and tells whether a station started. */
@OptIn(UnstableApi::class)
internal class LiveStreamListener(
    private val player: Player,
    private val retryPolicy: LiveStreamRetryPolicy,
    private val onStarted: (stationId: String) -> Unit,
    private val onStartFailed: (stationId: String) -> Unit,
) : Player.Listener {
    private var stationId: String? = null

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        // A new track title also replaces the media item, but the station stays the same.
        if (mediaItem?.mediaId == stationId) return
        stationId = mediaItem?.mediaId
        retryPolicy.hasPlayed = false
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (!isPlaying) return
        retryPolicy.hasPlayed = true
        stationId?.let(onStarted)
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        // A paused live stream would continue from the past, and its download would go on for a while.
        if (!playWhenReady) player.stop()
    }

    override fun onMetadata(metadata: Metadata) {
        val track = metadata.icyTitle() ?: return
        val item = player.currentMediaItem ?: return
        if (item.mediaMetadata.title != track) {
            player.replaceMediaItem(player.currentMediaItemIndex, item.withTrackTitle(track))
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED && player.playWhenReady && retryPolicy.hasPlayed) {
            Timber.i("The live stream ended, reconnecting")
            restart()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        Timber.w(error, "Playback failed: %s", error.errorCodeName)
        when {
            error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> restart()
            error.errorCode in STATION_ERRORS && !retryPolicy.hasPlayed -> stationId?.let(onStartFailed)
        }
    }

    /** Does not wait for the next attempt, which may be half a minute away. */
    fun onNetworkReturned() {
        if (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING && retryPolicy.hasPlayed) {
            Timber.i("The network is back, reconnecting")
            player.stop()
            player.prepare()
        }
    }

    private fun restart() {
        // The next attempt has to reach playback again, otherwise it would repeat forever.
        retryPolicy.hasPlayed = false
        player.seekToDefaultPosition()
        player.prepare()
    }

    /** Some stations send only numbers instead of a title. */
    private fun Metadata.icyTitle(): String? = (0 until length())
        .firstNotNullOfOrNull { (get(it) as? IcyInfo)?.title }
        ?.trim()
        ?.takeIf { title -> title.any(Char::isLetter) }
}
