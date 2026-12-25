package com.waveskein.domain.repository

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeFavoriteRepository : FavoriteRepository {
    private val saved = MutableStateFlow(emptyList<Favorite>())

    override val favorites: Flow<List<Station>> =
        saved.map { rows -> rows.sortedByDescending { it.addedAt }.map { it.station } }

    override suspend fun toggle(station: Station) {
        if (remove(station.id) == null) add(listOf(Favorite(station, Instant.EPOCH)))
    }

    override suspend fun getAll() = saved.value

    override suspend fun remove(stationId: String): Favorite? {
        val found = saved.value.find { it.station.id == stationId }
        if (found != null) saved.update { it - found }
        return found
    }

    override suspend fun add(favorites: List<Favorite>): Int {
        val ids = saved.value.map { it.station.id }
        val added = favorites.filter { it.station.id !in ids }
        saved.update { it + added }
        return added.size
    }
}
