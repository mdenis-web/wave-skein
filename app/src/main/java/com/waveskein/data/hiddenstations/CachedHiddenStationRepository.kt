package com.waveskein.data.hiddenstations

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.data.DeviceOnly
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.repository.HiddenStationRepository
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import timber.log.Timber

@Singleton
class CachedHiddenStationRepository @Inject constructor(
    private val api: HiddenStationsApi,
    @param:DeviceOnly private val dataStore: DataStore<Preferences>,
    private val builtIn: BuiltInHiddenStations,
    private val clock: Clock,
) : HiddenStationRepository {
    private val mutex = Mutex()

    // The app works without the list, so a storage error must not break it.
    override val hidden: Flow<HiddenStations> = dataStore.data
        .map { it.readList() }
        .catch { e ->
            if (e !is IOException) throw e
            Timber.w(e, "Could not read hidden stations")
            emit(builtIn.list)
        }.distinctUntilChanged()

    override suspend fun refreshIfOld() = mutex.withLock {
        try {
            if (!isOld()) return@withLock
            val list = load()
            dataStore.edit { preferences ->
                preferences[KEY_CHECKED_AT] = clock.millis()
                if (list != null) {
                    preferences[KEY_LIST] = Json.encodeToString(list)
                    preferences[KEY_APP_VERSION] = builtIn.appVersion
                }
            }
        } catch (e: IOException) {
            // The time is not saved, so the next start asks again.
            Timber.w(e, "Could not refresh hidden stations")
        }
    }

    /** Null when the server answers with something else. The old list then stays for another day. */
    private suspend fun load(): HiddenStationsDto? = try {
        api.load()
    } catch (e: HttpException) {
        Timber.w(e, "No list of hidden stations")
        null
    } catch (e: SerializationException) {
        Timber.w(e, "The list of hidden stations is damaged")
        null
    }

    private suspend fun isOld(): Boolean {
        val saved = dataStore.data.first()
        val checkedAt = saved[KEY_CHECKED_AT]
            ?.takeIf { saved[KEY_APP_VERSION] == builtIn.appVersion }
            ?.let(Instant::ofEpochMilli)
            ?: return true
        val now = clock.instant()
        // The clock of the device may have been moved back.
        return checkedAt > now || Duration.between(checkedAt, now) >= LIFETIME
    }

    /**
     * A received list replaces the built-in one, so a station can be shown again without a new version of the app.
     * After an update the built-in list may be the newer one, so both are used until the next answer.
     */
    private fun Preferences.readList(): HiddenStations {
        val received = this[KEY_LIST]?.let(::parse) ?: return builtIn.list
        return if (this[KEY_APP_VERSION] == builtIn.appVersion) received else received + builtIn.list
    }

    private fun parse(json: String): HiddenStations? = try {
        Json.decodeFromString<HiddenStationsDto>(json).toDomain()
    } catch (e: SerializationException) {
        Timber.w(e, "The saved list of hidden stations is damaged")
        null
    }

    private companion object {
        val LIFETIME: Duration = Duration.ofDays(1)
        val KEY_LIST = stringPreferencesKey("hidden_stations")
        val KEY_APP_VERSION = intPreferencesKey("hidden_stations_app_version")
        val KEY_CHECKED_AT = longPreferencesKey("hidden_stations_checked_at")
    }
}
