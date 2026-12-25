package com.waveskein.data.errorlog

import com.waveskein.InMemoryPreferences
import com.waveskein.MutableClock
import com.waveskein.domain.repository.ErrorRecord
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStoreErrorLogRepositoryTest {
    @Test
    fun `only the last twenty errors are kept`() = runTest {
        val now = Instant.parse("2026-12-24T12:00:00Z")
        val dataStore = InMemoryPreferences()
        val repository = DataStoreErrorLogRepository(dataStore, MutableClock(now))
        assertEquals(emptyList<ErrorRecord>(), repository.getAll())

        (1..21).forEach { repository.add("ERROR_$it", stationId = null) }
        repository.add("LAST", "a")

        val records = repository.getAll()
        assertEquals(20, records.size)
        assertEquals(ErrorRecord(now, "LAST", "a"), records.first())
        assertEquals("ERROR_3", records.last().type)
    }
}
