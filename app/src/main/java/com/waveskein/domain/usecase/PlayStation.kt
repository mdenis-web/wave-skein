package com.waveskein.domain.usecase

import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.StationRepository
import javax.inject.Inject

/** Starts playback and then tells the directory about it. */
class PlayStation @Inject constructor(private val player: RadioPlayer, private val stations: StationRepository) {
    suspend operator fun invoke(station: Station) {
        player.play(station)
        stations.reportClick(station.id)
    }
}
