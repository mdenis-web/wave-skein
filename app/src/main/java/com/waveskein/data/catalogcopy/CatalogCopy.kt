package com.waveskein.data.catalogcopy

import android.database.sqlite.SQLiteException
import com.waveskein.data.ApplicationScope
import com.waveskein.data.local.CatalogCopyDao
import com.waveskein.data.local.CatalogCopyEntity
import com.waveskein.data.local.toFields
import com.waveskein.data.radiobrowser.StationDto
import com.waveskein.data.radiobrowser.toStation
import com.waveskein.domain.model.Station
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import timber.log.Timber

/** The most popular stations from another host, for networks where the directory servers are blocked. */
@Singleton
class CatalogCopy @Inject constructor(
    private val api: CatalogCopyApi,
    private val dao: CatalogCopyDao,
    @param:ApplicationScope private val scope: CoroutineScope,
    private val clock: Clock,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var job: Job? = null

    @Volatile
    private var failedAt: Instant? = null

    suspend fun getAll(): List<Station> = try {
        dao.getAll().map { it.station.toDomain() }
    } catch (e: SQLiteException) {
        Timber.w(e, "Could not read the catalog copy")
        emptyList()
    }

    /**
     * Downloads the copy when it is missing or old. Waits only for the first copy, an old one is good enough.
     * Returns true when the first copy has appeared.
     */
    suspend fun update(): Boolean {
        val savedAt = savedAt()
        if (savedAt != null && isRecent(savedAt, LIFETIME)) return false
        val running = mutex.withLock { job?.takeIf { it.isActive } ?: start() }
        if (savedAt == null) running?.join()
        return savedAt == null && savedAt() != null
    }

    /** The download goes on when the user changes the search, and the next search joins it. */
    private fun start(): Job? {
        if (failedAt?.let { isRecent(it, RETRY_PAUSE) } == true) return null
        return scope.launch { download() }.also { job = it }
    }

    private suspend fun download() {
        failedAt = try {
            val stations = load()
            if (stations.isEmpty()) throw IOException("The catalog copy is empty")
            val now = clock.millis()
            dao.replaceAll(stations.map { CatalogCopyEntity(it.toFields(), now) })
            null
        } catch (e: IOException) {
            timeOfFailure(e)
        } catch (e: HttpException) {
            timeOfFailure(e)
        } catch (e: SQLiteException) {
            timeOfFailure(e)
        }
    }

    private fun timeOfFailure(e: Exception): Instant {
        Timber.w(e, "Could not download the catalog copy")
        return clock.instant()
    }

    private suspend fun load(): List<Station> = withContext(Dispatchers.IO) {
        api.load().use { body ->
            GZIPInputStream(body.byteStream()).bufferedReader().useLines { lines ->
                lines.mapNotNull(::parse).toList()
            }
        }
    }

    /** One damaged line does not spoil the others. */
    private fun parse(line: String): Station? = try {
        json.decodeFromString<StationDto>(line).toStation()
    } catch (e: SerializationException) {
        Timber.w(e, "A damaged station in the catalog copy")
        null
    }

    private suspend fun savedAt(): Instant? = try {
        dao.savedAtMs()?.let(Instant::ofEpochMilli)
    } catch (e: SQLiteException) {
        Timber.w(e, "Could not check the catalog copy")
        null
    }

    /** False for the future too: the clock of the device may have been moved back. */
    private fun isRecent(time: Instant, limit: Duration): Boolean {
        val age = Duration.between(time, clock.instant())
        return !age.isNegative && age < limit
    }

    private companion object {
        val LIFETIME: Duration = Duration.ofDays(7)

        /** Without it every search would wait for one more server that does not answer. */
        val RETRY_PAUSE: Duration = Duration.ofMinutes(1)
    }
}
