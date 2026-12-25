package com.waveskein.data.local

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.FavoriteRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomFavoriteRepository @Inject constructor(private val dao: FavoriteDao, private val clock: Clock) :
    FavoriteRepository {
    override val favorites: Flow<List<Station>> = dao.observe().map { rows -> rows.map { it.station.toDomain() } }

    override suspend fun toggle(station: Station) = dao.toggle(FavoriteEntity(station.toFields(), clock.millis()))

    override suspend fun getAll(): List<Favorite> = dao.getAll().map { it.toDomain() }

    override suspend fun remove(stationId: String): Favorite? = dao.remove(stationId)?.toDomain()

    override suspend fun add(favorites: List<Favorite>): Int =
        dao.insertNew(favorites.map { FavoriteEntity(it.station.toFields(), it.addedAt.toEpochMilli()) })
            .count { it != ALREADY_SAVED }

    private fun FavoriteEntity.toDomain() = Favorite(station.toDomain(), Instant.ofEpochMilli(addedAtMs))

    private companion object {
        const val ALREADY_SAVED = -1L
    }
}
