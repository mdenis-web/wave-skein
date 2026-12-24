package com.waveskein.data

import android.database.sqlite.SQLiteException
import com.waveskein.data.local.CachedStationDao
import com.waveskein.data.local.CachedStationEntity
import com.waveskein.data.local.FavoriteDao
import com.waveskein.data.local.toFields
import com.waveskein.data.radiobrowser.RadioBrowserSource
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.StationRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import timber.log.Timber

/** Searches the online directory and saves what it found for the time without a network. */
class CachingStationRepository @Inject constructor(
    private val source: RadioBrowserSource,
    private val cache: CachedStationDao,
    private val favorites: FavoriteDao,
    private val clock: Clock,
) : StationRepository {
    override suspend fun search(name: String, codec: String?): Result<List<Station>> =
        source.search(name, codec).onSuccess { save(it) }

    override suspend fun searchSaved(name: String, codec: String?): List<Station> = try {
        cache.getAll()
            .map { it.station.toDomain() }
            .filter { it.name.contains(name.trim(), ignoreCase = true) && (codec == null || it.codec == codec) }
            .take(RadioBrowserSource.PAGE_SIZE)
    } catch (e: SQLiteException) {
        Timber.w(e, "Could not read saved stations")
        emptyList()
    }

    override suspend fun reportClick(stationId: String) = source.reportClick(stationId)

    /** Old stations are removed only after a successful search, so they stay available while there is no network. */
    private suspend fun save(stations: List<Station>) {
        val now = clock.instant()
        val fields = stations.map { it.toFields() }
        try {
            cache.upsert(fields.map { CachedStationEntity(it, now.toEpochMilli()) })
            cache.deleteSavedBefore((now - LIFETIME).toEpochMilli())
            favorites.update(fields)
        } catch (e: SQLiteException) {
            Timber.w(e, "Could not save stations")
        }
    }

    private companion object {
        val LIFETIME: Duration = Duration.ofDays(1)
    }
}
