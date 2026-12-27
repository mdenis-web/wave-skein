package com.waveskein.data.radiobrowser

import com.waveskein.domain.model.MAX_AUDIO_BITRATE_KBPS
import com.waveskein.domain.model.SiteIcon
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.model.sortedBy
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Stations from the online directory. */
class RadioBrowserSource @Inject constructor(private val api: RadioBrowserApi, private val servers: ServerPool) {
    /**
     * The directory accepts one value per field. When a field has several values, each of them needs its own request,
     * and the other fields with several values are checked here.
     */
    suspend fun search(query: StationQuery, page: Int): Result<StationPage> {
        val fields = listOf(
            Field("countrycode", query.filter.countryCodes),
            Field("language", query.filter.languages),
            Field("tag", query.filter.genres),
        )
        val split = fields.find { it.values.size > 1 }
        val common = query.commonParameters() +
            fields.filter { it.values.size == 1 }.associate { it.parameter to it.values.single() }
        val limit = when {
            split != null -> MERGED_PAGE_SIZE
            query.sort == StationSort.RANDOM -> RANDOM_PAGE_SIZE
            else -> PAGE_SIZE
        }

        val answers = coroutineScope {
            val requests = split?.run { values.map { common + (parameter to it) } } ?: listOf(common)
            requests.map { async { load(it, limit, offset = page * limit) } }.awaitAll()
        }
        // A list without one of the values would look complete, so a single failure fails the whole search.
        val found = answers.map { answer -> answer.getOrElse { return Result.failure(it) } }
        val stations = found.flatten().mapNotNull { it.toStation() }.distinctBy { it.id }
        return Result.success(
            StationPage(
                stations = if (split == null) stations else stations.merge(query),
                // Each random answer is a new selection, so it has no next page.
                hasMore = query.sort != StationSort.RANDOM && found.any { it.size == limit },
            ),
        )
    }

    suspend fun reportClick(stationId: String) {
        // A race could count one start of the station twice.
        servers.request(raceDelay = null) { baseUrl -> api.reportClick("$baseUrl/json/url/$stationId") }
    }

    private suspend fun load(parameters: Map<String, String>, limit: Int, offset: Int): Result<List<StationDto>> {
        val raceDelay = if (limit == MERGED_PAGE_SIZE) LARGE_PAGE_RACE_DELAY else RACE_DELAY
        return servers.request(raceDelay) { baseUrl ->
            api.search("$baseUrl/json/stations/search", parameters, limit, offset)
        }
    }

    private fun List<Station>.merge(query: StationQuery): List<Station> {
        // The directory has already checked the fields with one value, and it does that less strictly.
        fun Set<String>.ifSeveral() = if (size > 1) this else emptySet()
        val filter = StationFilter(
            languages = query.filter.languages.ifSeveral(),
            countryCodes = query.filter.countryCodes.ifSeveral(),
            genres = query.filter.genres.ifSeveral(),
        )
        return filter(filter::matches).sortedBy(query.sort)
    }

    private fun StationQuery.commonParameters(): Map<String, String> = buildMap {
        if (name.isNotBlank()) put("name", name.trim())
        put("tagExact", "true")
        when (sort) {
            StationSort.POPULAR -> order("clickcount", isDescending = true)

            StationSort.LEAST_POPULAR -> order("clickcount", isDescending = false)

            StationSort.BEST_QUALITY -> {
                order("bitrate", isDescending = true)
                put("bitrateMax", MAX_AUDIO_BITRATE_KBPS.toString())
            }

            StationSort.LOWEST_QUALITY -> {
                order("bitrate", isDescending = false)
                put("bitrateMin", "1")
            }

            StationSort.RANDOM -> put("order", "random")
        }
    }

    private fun MutableMap<String, String>.order(field: String, isDescending: Boolean) {
        put("order", field)
        put("reverse", isDescending.toString())
    }

    private class Field(val parameter: String, val values: Set<String>)

    private companion object {
        const val PAGE_SIZE = 50
        const val RANDOM_PAGE_SIZE = 100
        const val MERGED_PAGE_SIZE = 500

        /** A little longer than a healthy server needs, so that usually only one server is asked. */
        val RACE_DELAY = 1.seconds
        val LARGE_PAGE_RACE_DELAY = 2.5.seconds
    }
}

/** Larger values are mistakes: they are in bits per second. */
private const val MAX_BITRATE_KBPS = 5_000
private const val BITS_IN_KILOBIT = 1_000

/** Returns null when the station has no stream address and cannot be played. */
internal fun StationDto.toStation(): Station? {
    val streamUrl = resolvedUrl.ifBlank { url }.trim()
    if (streamUrl.isEmpty()) return null
    return Station(
        id = id,
        name = name.trim(),
        streamUrl = streamUrl,
        faviconUrl = favicon.trim().takeIf { it.startsWith("http", ignoreCase = true) } ?: SiteIcon.of(homepage),
        country = country.trim(),
        countryCode = countryCode.trim().uppercase(),
        languages = language.splitValues(),
        tags = tags.splitValues(),
        codec = codec.takeUnless { it.equals("UNKNOWN", ignoreCase = true) }.orEmpty(),
        bitrateKbps = if (bitrate > MAX_BITRATE_KBPS) bitrate / BITS_IN_KILOBIT else bitrate,
        isHls = hls == 1,
        clickCount = clickCount,
    )
}

private fun String.splitValues(): List<String> =
    lowercase().split(",").map(String::trim).filter(String::isNotEmpty).distinct()
