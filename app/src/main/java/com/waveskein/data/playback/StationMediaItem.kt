package com.waveskein.data.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.waveskein.domain.model.Station

private const val EXTRA_NAME = "name"
private const val EXTRA_FAVICON = "favicon"
private const val EXTRA_COUNTRY = "country"
private const val EXTRA_COUNTRY_CODE = "country_code"
private const val EXTRA_LANGUAGES = "languages"
private const val EXTRA_TAGS = "tags"
private const val EXTRA_CODEC = "codec"
private const val EXTRA_BITRATE = "bitrate"
private const val EXTRA_IS_HLS = "is_hls"
private const val EXTRA_CLICKS = "clicks"

/**
 * The stream address goes to request metadata, because a controller does not send the URI itself.
 * The rest of the station goes there too, so a reopened app knows what the service is playing.
 */
internal fun Station.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putString(EXTRA_NAME, name)
        putString(EXTRA_FAVICON, faviconUrl)
        putString(EXTRA_COUNTRY, country)
        putString(EXTRA_COUNTRY_CODE, countryCode)
        putStringArray(EXTRA_LANGUAGES, languages.toTypedArray())
        putStringArray(EXTRA_TAGS, tags.toTypedArray())
        putString(EXTRA_CODEC, codec)
        putInt(EXTRA_BITRATE, bitrateKbps)
        putBoolean(EXTRA_IS_HLS, isHls)
        putInt(EXTRA_CLICKS, clickCount)
    }
    val request = MediaItem.RequestMetadata.Builder()
        .setMediaUri(streamUrl.toUri())
        .setExtras(extras)
        .build()
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setStation(name)
        .setArtworkUri(faviconUrl.ifEmpty { null }?.toUri())
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setRequestMetadata(request)
        .setMediaMetadata(metadata)
        .build()
}

internal fun MediaItem.toStation(): Station {
    val extras = requestMetadata.extras ?: Bundle.EMPTY
    return Station(
        id = mediaId,
        name = extras.getString(EXTRA_NAME).orEmpty(),
        streamUrl = requestMetadata.mediaUri?.toString().orEmpty(),
        faviconUrl = extras.getString(EXTRA_FAVICON).orEmpty(),
        country = extras.getString(EXTRA_COUNTRY).orEmpty(),
        countryCode = extras.getString(EXTRA_COUNTRY_CODE).orEmpty(),
        languages = extras.getStringArray(EXTRA_LANGUAGES)?.toList().orEmpty(),
        tags = extras.getStringArray(EXTRA_TAGS)?.toList().orEmpty(),
        codec = extras.getString(EXTRA_CODEC).orEmpty(),
        bitrateKbps = extras.getInt(EXTRA_BITRATE),
        isHls = extras.getBoolean(EXTRA_IS_HLS),
        clickCount = extras.getInt(EXTRA_CLICKS),
    )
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
