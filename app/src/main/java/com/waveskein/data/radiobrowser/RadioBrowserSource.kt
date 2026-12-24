package com.waveskein.data.radiobrowser

import com.waveskein.domain.model.Station
import javax.inject.Inject

/** Stations from the online directory. */
class RadioBrowserSource @Inject constructor(private val api: RadioBrowserApi, private val servers: ServerPool) {
    suspend fun search(name: String, codec: String?): Result<List<Station>> = servers
        .request { baseUrl ->
            api.search(
                url = "$baseUrl/json/stations/search",
                name = name.trim().ifEmpty { null },
                codec = codec,
                limit = PAGE_SIZE,
            )
        }.map { stations -> stations.mapNotNull { it.toStation() }.distinctBy { it.id } }

    suspend fun reportClick(stationId: String) {
        servers.request { baseUrl -> api.reportClick("$baseUrl/json/url/$stationId") }
    }

    companion object {
        const val PAGE_SIZE = 100
    }
}

/** Returns null when the station has no stream address and cannot be played. */
internal fun StationDto.toStation(): Station? {
    val streamUrl = resolvedUrl.ifBlank { url }.trim()
    if (streamUrl.isEmpty()) return null
    return Station(
        id = id,
        name = name.trim(),
        streamUrl = streamUrl,
        faviconUrl = favicon.trim(),
        country = country.trim(),
        countryCode = countryCode.trim().uppercase(),
        languages = language.splitValues(),
        tags = tags.splitValues(),
        codec = codec.takeUnless { it.equals("UNKNOWN", ignoreCase = true) }.orEmpty(),
        bitrateKbps = bitrate,
        isHls = hls == 1,
        clickCount = clickCount,
    )
}

private fun String.splitValues(): List<String> = split(",").map(String::trim).filter(String::isNotEmpty).distinct()
