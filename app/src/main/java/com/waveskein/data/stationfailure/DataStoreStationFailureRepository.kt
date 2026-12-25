package com.waveskein.data.stationfailure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.data.DeviceOnly
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.repository.StationFailureRepository
import java.io.IOException
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

class DataStoreStationFailureRepository @Inject constructor(
    @param:DeviceOnly private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) : StationFailureRepository {
    // The list works without the marks, so a storage error must not break it.
    override val failures: Flow<Map<String, StationFailure>> = dataStore.data
        .map { it.readFailures() }
        .catch { e ->
            if (e !is IOException) throw e
            Timber.w(e, "Could not read station failures")
            emit(emptyMap())
        }.distinctUntilChanged()

    override suspend fun recordFailure(stationId: String) = update { failures ->
        failures + (stationId to StationFailure.next(failures[stationId], clock.instant()))
    }

    override suspend fun recordSuccess(stationId: String) = update { it - stationId }

    override suspend fun clear() = update { emptyMap() }

    private suspend fun update(change: (Map<String, StationFailure>) -> Map<String, StationFailure>) {
        try {
            dataStore.edit { preferences ->
                val now = clock.instant()
                val changed = change(preferences.readFailures()).filterValues { !it.isExpired(now) }
                preferences[KEY] = Json.encodeToString(changed.mapValues { (_, failure) -> failure.toStored() })
            }
        } catch (e: IOException) {
            Timber.w(e, "Could not save station failures")
        }
    }

    private fun Preferences.readFailures(): Map<String, StationFailure> {
        val json = this[KEY] ?: return emptyMap()
        return try {
            Json.decodeFromString<Map<String, StoredFailure>>(json).mapValues { (_, stored) -> stored.toDomain() }
        } catch (e: SerializationException) {
            Timber.w(e, "Station failures are damaged")
            emptyMap()
        }
    }

    @Serializable
    private data class StoredFailure(val count: Int, val lastFailureMs: Long) {
        fun toDomain() = StationFailure(count, Instant.ofEpochMilli(lastFailureMs))
    }

    private fun StationFailure.toStored() = StoredFailure(count, lastFailure.toEpochMilli())

    private companion object {
        val KEY = stringPreferencesKey("station_failures")
    }
}
