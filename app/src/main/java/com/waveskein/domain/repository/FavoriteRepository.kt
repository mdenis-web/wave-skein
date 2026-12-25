package com.waveskein.domain.repository

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    /** The last added station comes first. Available without a network. */
    val favorites: Flow<List<Station>>

    /** Adds the station, or removes it when it is already a favorite. */
    suspend fun toggle(station: Station)

    suspend fun getAll(): List<Favorite>

    /** Returns what was removed, so that it can be added back. */
    suspend fun remove(stationId: String): Favorite?

    /** Keeps the times they were added. Skips stations that are favorites already, returns the number of new ones. */
    suspend fun add(favorites: List<Favorite>): Int
}
