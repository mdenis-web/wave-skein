package com.waveskein.data.radiobrowser

import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.StationRepository
import javax.inject.Inject

class RadioBrowserRepository @Inject constructor(private val api: RadioBrowserApi, private val servers: ServerPool) :
    StationRepository {
    override suspend fun search(name: String, codec: String?): Result<List<Station>> = servers
        .request { baseUrl ->
            api.search(
                url = "$baseUrl/json/stations/search",
                name = name.trim().ifEmpty { null },
                codec = codec,
                limit = PAGE_SIZE,
            )
        }.map { stations -> stations.mapNotNull { it.toStation() }.distinctBy { it.id } }

    override suspend fun reportClick(stationId: String) {
        servers.request { baseUrl -> api.reportClick("$baseUrl/json/url/$stationId") }
    }

    private companion object {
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
        country = country.trim(),
        codec = codec.takeUnless { it.equals("UNKNOWN", ignoreCase = true) }.orEmpty(),
        bitrateKbps = bitrate,
        isHls = hls == 1,
    )
}
