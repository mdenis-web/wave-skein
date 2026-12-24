package com.waveskein.data.local

import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.FavoriteRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomFavoriteRepository @Inject constructor(private val dao: FavoriteDao, private val clock: Clock) :
    FavoriteRepository {
    override val favorites: Flow<List<Station>> = dao.observe().map { rows -> rows.map { it.station.toDomain() } }

    override suspend fun toggle(station: Station) = dao.toggle(FavoriteEntity(station.toFields(), clock.millis()))
}
