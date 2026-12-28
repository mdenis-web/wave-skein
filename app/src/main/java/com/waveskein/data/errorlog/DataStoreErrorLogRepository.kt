package com.waveskein.data.errorlog

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.data.DeviceOnly
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.ErrorRecord
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

class DataStoreErrorLogRepository @Inject constructor(
    @param:DeviceOnly private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) : ErrorLogRepository {
    override suspend fun getAll(): List<ErrorRecord> = try {
        dataStore.data.first().readLog().map { ErrorRecord(Instant.ofEpochMilli(it.timeMs), it.type, it.stationId) }
    } catch (e: IOException) {
        Timber.w(e, "Could not read the error log")
        emptyList()
    }

    override suspend fun add(type: String, stationId: String?) {
        val record = StoredRecord(clock.millis(), type, stationId)
        try {
            dataStore.edit { preferences ->
                val others = preferences.readLog().filterNot { it.type == type && it.stationId == stationId }
                preferences[KEY] = Json.encodeToString((listOf(record) + others).take(MAX_RECORDS))
            }
        } catch (e: IOException) {
            Timber.w(e, "Could not save the error log")
        }
    }

    override suspend fun clear() {
        try {
            dataStore.edit { it.remove(KEY) }
        } catch (e: IOException) {
            Timber.w(e, "Could not clear the error log")
        }
    }

    /** Without the records that are too old to help. */
    private fun Preferences.readLog(): List<StoredRecord> = try {
        val oldestMs = clock.millis() - MAX_AGE.toMillis()
        this[KEY]?.let { Json.decodeFromString<List<StoredRecord>>(it) }.orEmpty().filter { it.timeMs >= oldestMs }
    } catch (e: SerializationException) {
        Timber.w(e, "The error log is damaged")
        emptyList()
    }

    @Serializable
    private data class StoredRecord(val timeMs: Long, val type: String, val stationId: String? = null)

    private companion object {
        const val MAX_RECORDS = 20
        val MAX_AGE: Duration = Duration.ofDays(30)
        val KEY = stringPreferencesKey("error_log")
    }
}
