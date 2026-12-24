package com.waveskein.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.repository.CatalogSettingsRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

class DataStoreCatalogSettingsRepository @Inject constructor(private val dataStore: DataStore<Preferences>) :
    CatalogSettingsRepository {
    // The catalog works with the default settings, so a storage error must not break it.
    override suspend fun load(): CatalogSettings = try {
        dataStore.data.first()[KEY]?.let { Json.decodeFromString<StoredSettings>(it).toDomain() } ?: CatalogSettings()
    } catch (e: IOException) {
        Timber.w(e, "Could not read catalog settings")
        CatalogSettings()
    } catch (e: SerializationException) {
        Timber.w(e, "Catalog settings are damaged")
        CatalogSettings()
    }

    override suspend fun save(settings: CatalogSettings) {
        val filter = settings.filter
        val stored = StoredSettings(settings.sort.name, filter.languages, filter.countryCodes, filter.genres)
        try {
            dataStore.edit { it[KEY] = Json.encodeToString(stored) }
        } catch (e: IOException) {
            Timber.w(e, "Could not save catalog settings")
        }
    }

    @Serializable
    private data class StoredSettings(
        val sort: String,
        val languages: Set<String>,
        val countryCodes: Set<String>,
        val genres: Set<String>,
    ) {
        fun toDomain() = CatalogSettings(
            sort = StationSort.entries.find { it.name == sort } ?: StationSort.POPULAR,
            filter = StationFilter(languages, countryCodes, genres),
        )
    }

    private companion object {
        val KEY = stringPreferencesKey("catalog_settings")
    }
}
