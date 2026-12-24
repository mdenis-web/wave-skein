package com.waveskein.domain.model

/** What the user is looking for. The default query is the list of popular stations. */
data class StationQuery(
    val name: String = "",
    val sort: StationSort = StationSort.POPULAR,
    val filter: StationFilter = StationFilter(),
) {
    /** Runs the query on stations that are already on the device. */
    fun applyTo(stations: List<Station>): List<Station> = stations
        .filter { it.name.contains(name.trim(), ignoreCase = true) && filter.matches(it) }
        .sortedBy(sort)
}

/** Uncompressed stereo sound. Almost all the streams above it are television channels. */
const val MAX_AUDIO_BITRATE_KBPS = 1_536

enum class StationSort { POPULAR, LEAST_POPULAR, BEST_QUALITY, LOWEST_QUALITY, RANDOM }

fun List<Station>.sortedBy(sort: StationSort): List<Station> = when (sort) {
    StationSort.POPULAR -> sortedByDescending { it.clickCount }

    StationSort.LEAST_POPULAR -> sortedBy { it.clickCount }

    StationSort.BEST_QUALITY -> filter {
        it.bitrateKbps <= MAX_AUDIO_BITRATE_KBPS
    }.sortedByDescending { it.bitrateKbps }

    // An unknown bitrate is not a low one.
    StationSort.LOWEST_QUALITY -> filter { it.bitrateKbps > 0 }.sortedBy { it.bitrateKbps }

    StationSort.RANDOM -> shuffled()
}

/** A station must match every field that is not empty, and any of the values inside a field. */
data class StationFilter(
    val languages: Set<String> = emptySet(),
    val countryCodes: Set<String> = emptySet(),
    val genres: Set<String> = emptySet(),
) {
    val count: Int get() = languages.size + countryCodes.size + genres.size

    fun matches(station: Station): Boolean = (languages.isEmpty() || station.languages.any { it in languages }) &&
        (countryCodes.isEmpty() || station.countryCode in countryCodes) &&
        (genres.isEmpty() || station.tags.any { it in genres })

    companion object {
        const val MAX_VALUES_PER_FIELD = 5
    }
}

data class StationPage(val stations: List<Station>, val hasMore: Boolean)

/** The part of the query that is remembered between launches. */
data class CatalogSettings(val sort: StationSort = StationSort.POPULAR, val filter: StationFilter = StationFilter())
