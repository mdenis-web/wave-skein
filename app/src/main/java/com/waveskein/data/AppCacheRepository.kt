package com.waveskein.data

import android.content.Context
import android.database.sqlite.SQLiteException
import coil3.SingletonImageLoader
import com.waveskein.data.local.CachedStationDao
import com.waveskein.data.local.CatalogCopyDao
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.StationFailureRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class AppCacheRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val stations: CachedStationDao,
    private val catalogCopy: CatalogCopyDao,
    private val stationFailures: StationFailureRepository,
) : CacheRepository {
    /** Counts the content of the station tables, because an empty database file still takes space. */
    override suspend fun sizeBytes(): Long = withContext(Dispatchers.IO) {
        val stationBytes = try {
            stations.sizeBytes() + catalogCopy.sizeBytes()
        } catch (e: SQLiteException) {
            Timber.w(e, "Could not measure saved stations")
            0
        }
        stationBytes + (SingletonImageLoader.get(context).diskCache?.size ?: 0)
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        try {
            stations.clear()
            catalogCopy.clear()
        } catch (e: SQLiteException) {
            Timber.w(e, "Could not remove saved stations")
        }
        SingletonImageLoader.get(context).run {
            memoryCache?.clear()
            diskCache?.clear()
        }
        stationFailures.clear()
    }
}
