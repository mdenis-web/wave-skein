package com.waveskein.data.radiobrowser

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.data.DeviceOnly
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import timber.log.Timber

/** Keeps the directory servers, the last working one first. Not backed up: another network may need another server. */
class ServerListStore @Inject constructor(@param:DeviceOnly private val dataStore: DataStore<Preferences>) {
    // The built-in servers replace the list, so a storage error must not break the catalog.
    suspend fun read(): List<String> = try {
        dataStore.data.first()[KEY]?.split(SEPARATOR).orEmpty()
    } catch (e: IOException) {
        Timber.w(e, "Could not read directory servers")
        emptyList()
    }

    suspend fun save(hosts: List<String>) {
        try {
            dataStore.edit { it[KEY] = hosts.joinToString(SEPARATOR) }
        } catch (e: IOException) {
            Timber.w(e, "Could not save directory servers")
        }
    }

    private companion object {
        const val SEPARATOR = ","
        val KEY = stringPreferencesKey("directory_servers")
    }
}
