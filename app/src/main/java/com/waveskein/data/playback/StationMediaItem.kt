package com.waveskein.data.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.waveskein.domain.model.Station

private const val EXTRA_IS_HLS = "is_hls"

/** The stream address goes to request metadata, because a controller does not send the URI itself. */
internal fun Station.toMediaItem(): MediaItem {
    val request = MediaItem.RequestMetadata.Builder()
        .setMediaUri(streamUrl.toUri())
        .setExtras(Bundle().apply { putBoolean(EXTRA_IS_HLS, isHls) })
        .build()
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setStation(name)
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setRequestMetadata(request)
        .setMediaMetadata(metadata)
        .build()
}

internal fun MediaItem.toPlayable(): MediaItem {
    val isHls = requestMetadata.extras?.getBoolean(EXTRA_IS_HLS) == true
    return buildUpon()
        .setUri(requestMetadata.mediaUri)
        .setMimeType(if (isHls) MimeTypes.APPLICATION_M3U8 else null)
        .build()
}

internal fun MediaItem.withTrackTitle(track: String): MediaItem {
    val metadata = mediaMetadata.buildUpon()
        .setTitle(track)
        .setArtist(mediaMetadata.station)
        .build()
    return buildUpon().setMediaMetadata(metadata).build()
}
