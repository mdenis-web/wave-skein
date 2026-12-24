package com.waveskein.domain.repository

import com.waveskein.domain.model.Station
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    /** The last added station comes first. Available without a network. */
    val favorites: Flow<List<Station>>

    /** Adds the station, or removes it when it is already a favorite. */
    suspend fun toggle(station: Station)
}
