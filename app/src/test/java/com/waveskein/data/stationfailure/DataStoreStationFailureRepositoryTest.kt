package com.waveskein.data.stationfailure

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.waveskein.domain.model.StationFailure
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreStationFailureRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock(Instant.parse("2026-12-24T12:00:00Z"))

    @Test
    fun `station is unavailable after two failures`() = runTest {
        val repository = createRepository()

        repository.recordFailure("a")
        assertFalse(repository.isUnavailable("a"))

        repository.recordFailure("a")
        assertTrue(repository.isUnavailable("a"))
        assertFalse(repository.isUnavailable("b"))
    }

    @Test
    fun `mark disappears after a day`() = runTest {
        val repository = createRepository()
        repeat(2) { repository.recordFailure("a") }

        clock.now += Duration.ofDays(1)

        assertFalse(repository.isUnavailable("a"))
    }

    @Test
    fun `old failure is not counted`() = runTest {
        val repository = createRepository()
        repository.recordFailure("a")
        clock.now += Duration.ofDays(1)

        repository.recordFailure("a")

        assertEquals(mapOf("a" to StationFailure(1, clock.now)), repository.failures.first())
    }

    @Test
    fun `successful start removes the mark`() = runTest {
        val repository = createRepository()
        repeat(2) { repository.recordFailure("a") }

        repository.recordSuccess("a")

        assertTrue(repository.failures.first().isEmpty())
    }

    private fun TestScope.createRepository() = DataStoreStationFailureRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("test.preferences_pb") },
        clock,
    )

    private suspend fun DataStoreStationFailureRepository.isUnavailable(id: String): Boolean =
        failures.first()[id]?.isUnavailable(clock.now) == true
}

private class MutableClock(var now: Instant) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
