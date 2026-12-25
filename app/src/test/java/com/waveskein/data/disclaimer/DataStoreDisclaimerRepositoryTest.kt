package com.waveskein.data.disclaimer

import com.waveskein.InMemoryPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataStoreDisclaimerRepositoryTest {
    @Test
    fun `consent is remembered`() = runTest {
        val dataStore = InMemoryPreferences()
        val repository = DataStoreDisclaimerRepository(dataStore)
        assertFalse(repository.isAccepted.first())

        repository.accept()

        assertTrue(repository.isAccepted.first())
        assertTrue(DataStoreDisclaimerRepository(dataStore).isAccepted.first())
    }
}
