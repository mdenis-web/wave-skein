package com.waveskein.domain.model

/** Whole tags only: "adult" is not here, because it usually means a radio format for grown-up listeners. */
val ADULT_TAGS = setOf("erotic", "explicit", "nsfw", "porn", "xxx")

/** What the app must not show: the published list, and stations that mark themselves as material for adults. */
data class HiddenStations(val stationIds: Set<String> = emptySet(), val logoIds: Set<String> = emptySet()) {
    fun hides(station: Station): Boolean = station.id in stationIds || station.tags.any { it.lowercase() in ADULT_TAGS }

    fun applyTo(stations: List<Station>): List<Station> = stations.filterNot(::hides).map(::withoutHiddenLogo)

    operator fun plus(other: HiddenStations) = HiddenStations(stationIds + other.stationIds, logoIds + other.logoIds)

    fun withoutHiddenLogo(station: Station): Station =
        if (station.id in logoIds) station.copy(faviconUrl = "") else station
}
