package com.waveskein.domain.usecase

import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.player.ShownStations
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.StationRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Finds the station for the "Next" and "Previous" buttons. */
class FindNeighborStation @Inject constructor(
    private val favorites: FavoriteRepository,
    private val shown: ShownStations,
    private val stations: StationRepository,
) {
    /**
     * Goes through the favorites when there are enough of them, otherwise through the catalog. The list is a circle.
     * Returns null when there is nothing to switch to.
     */
    suspend operator fun invoke(currentId: String, isNext: Boolean): Station? {
        val list = favorites.favorites.first().takeIf { it.size >= MIN_FAVORITES }
            ?: shown.stations.ifEmpty { stations.searchSaved(StationQuery()) }
        val current = list.indexOfFirst { it.id == currentId }
        val target = when {
            list.isEmpty() -> return null
            isNext -> (current + 1) % list.size
            current <= 0 -> list.lastIndex
            else -> current - 1
        }
        return list[target].takeIf { it.id != currentId }
    }

    private companion object {
        const val MIN_FAVORITES = 3
    }
}
