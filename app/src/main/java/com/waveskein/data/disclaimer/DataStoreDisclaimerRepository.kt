package com.waveskein.data.disclaimer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.waveskein.data.DeviceOnly
import com.waveskein.domain.repository.DisclaimerRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import timber.log.Timber

/** Not backed up: on a new device the user confirms the age and accepts the terms again. */
class DataStoreDisclaimerRepository @Inject constructor(
    @param:DeviceOnly private val dataStore: DataStore<Preferences>,
) : DisclaimerRepository {
    /** Lets the user go on when the storage does not work. The question then returns on the next start. */
    private val isAcceptedNow = MutableStateFlow(false)

    private val isStored = dataStore.data
        .map { (it[KEY] ?: 0) >= TEXT_VERSION }
        .catch { e ->
            if (e !is IOException) throw e
            Timber.w(e, "Could not read the disclaimer mark")
            emit(false)
        }

    override val isAccepted: Flow<Boolean> = combine(isStored, isAcceptedNow) { stored, now -> stored || now }

    override suspend fun accept() {
        isAcceptedNow.value = true
        try {
            dataStore.edit { it[KEY] = TEXT_VERSION }
        } catch (e: IOException) {
            Timber.w(e, "Could not save the disclaimer mark")
        }
    }

    private companion object {
        /** Raise it when the text changes in a way that needs a new consent. */
        const val TEXT_VERSION = 1
        val KEY = intPreferencesKey("accepted_disclaimer_version")
    }
}
