package com.waveskein.data.local

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.HiddenStationRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomFavoriteRepository @Inject constructor(
    private val dao: FavoriteDao,
    private val clock: Clock,
    hiddenStations: HiddenStationRepository,
) : FavoriteRepository {
    /** A hidden station stays in the database, so it returns to its place when it is allowed again. */
    override val favorites: Flow<List<Station>> = combine(dao.observe(), hiddenStations.hidden) { rows, hidden ->
        hidden.applyTo(rows.map { it.station.toDomain() })
    }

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
