package com.waveskein.data

import com.waveskein.InMemoryPreferences
import com.waveskein.domain.model.AlertVoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStoreAlertVoiceRepositoryTest {
    private val preferences = InMemoryPreferences()

    @Test
    fun `the chosen voice is kept`() = runTest {
        assertEquals(AlertVoice.FEMALE, DataStoreAlertVoiceRepository(preferences).voice.first())

        DataStoreAlertVoiceRepository(preferences).setVoice(AlertVoice.MALE)

        assertEquals(AlertVoice.MALE, DataStoreAlertVoiceRepository(preferences).voice.first())
    }
}
