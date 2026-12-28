package com.waveskein.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.waveskein.domain.model.AlertVoice
import com.waveskein.domain.repository.AlertVoiceRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber

class DataStoreAlertVoiceRepository @Inject constructor(private val dataStore: DataStore<Preferences>) :
    AlertVoiceRepository {
    override val voice: Flow<AlertVoice> = dataStore.data
        .map { stored -> AlertVoice.entries.find { it.name == stored[KEY] } ?: AlertVoice.FEMALE }
        .catch { e ->
            if (e !is IOException) throw e
            Timber.w(e, "Could not read the alert voice")
            emit(AlertVoice.FEMALE)
        }

    override suspend fun setVoice(voice: AlertVoice) {
        try {
            dataStore.edit { it[KEY] = voice.name }
        } catch (e: IOException) {
            Timber.w(e, "Could not save the alert voice")
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("alert_voice")
    }
}
