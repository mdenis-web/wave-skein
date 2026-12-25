package com.waveskein.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.InMemoryPreferences
import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationSort
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStoreCatalogSettingsRepositoryTest {
    private val dataStore = InMemoryPreferences()
    private val repository = DataStoreCatalogSettingsRepository(dataStore)

    @Test
    fun `sort and filters are remembered`() = runTest {
        assertEquals(CatalogSettings(), repository.load())
        val settings = CatalogSettings(
            StationSort.RANDOM,
            StationFilter(languages = setOf("english"), countryCodes = setOf("DE"), genres = setOf("jazz", "rock")),
        )

        repository.save(settings)

        assertEquals(settings, repository.load())
    }

    @Test
    fun `damaged settings are replaced by the default ones`() = runTest {
        dataStore.edit { it[stringPreferencesKey("catalog_settings")] = "{" }

        assertEquals(CatalogSettings(), repository.load())
    }
}
