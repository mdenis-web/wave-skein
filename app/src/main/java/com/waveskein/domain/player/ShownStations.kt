package com.waveskein.domain.player

import com.waveskein.domain.model.Station
import javax.inject.Inject
import javax.inject.Singleton

/** The last list of the catalog, for switching stations when the screen is closed. */
@Singleton
class ShownStations @Inject constructor() {
    @Volatile
    var stations: List<Station> = emptyList()
}
