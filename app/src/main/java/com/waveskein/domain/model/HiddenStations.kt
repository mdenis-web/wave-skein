package com.waveskein.domain.model

/** What the app must not show after a request of a rights holder. */
data class HiddenStations(val stationIds: Set<String> = emptySet(), val logoIds: Set<String> = emptySet()) {
    fun applyTo(stations: List<Station>): List<Station> =
        stations.filter { it.id !in stationIds }.map(::withoutHiddenLogo)

    fun withoutHiddenLogo(station: Station): Station =
        if (station.id in logoIds) station.copy(faviconUrl = "") else station
}
