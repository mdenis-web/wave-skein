package com.waveskein.data.errorlog

import com.waveskein.InMemoryPreferences
import com.waveskein.MutableClock
import com.waveskein.domain.repository.ErrorRecord
import java.time.Duration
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

    @Test
    fun `a repeated error is kept once, with the last time`() = runTest {
        val clock = MutableClock(Instant.parse("2026-12-24T12:00:00Z"))
        val repository = DataStoreErrorLogRepository(InMemoryPreferences(), clock)
        repository.add("STATION_UNAVAILABLE", "a")
        repository.add("STATION_UNAVAILABLE", "b")
        clock.now += Duration.ofHours(1)
        repository.add("STATION_UNAVAILABLE", "a")

        assertEquals(listOf("a", "b"), repository.getAll().map { it.stationId })
        assertEquals(clock.now, repository.getAll().first().time)
    }

    @Test
    fun `errors disappear after a month or when they are cleared`() = runTest {
        val clock = MutableClock(Instant.parse("2026-12-24T12:00:00Z"))
        val repository = DataStoreErrorLogRepository(InMemoryPreferences(), clock)
        repository.add("OLD", null)
        clock.now += Duration.ofDays(31)
        assertEquals(emptyList<ErrorRecord>(), repository.getAll())

        repository.add("NEW", null)
        repository.clear()
        assertEquals(emptyList<ErrorRecord>(), repository.getAll())
    }
}
