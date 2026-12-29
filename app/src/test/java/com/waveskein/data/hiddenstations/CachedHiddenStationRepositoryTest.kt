package com.waveskein.data.hiddenstations

import com.waveskein.InMemoryPreferences
import com.waveskein.MutableClock
import com.waveskein.data.hiddenstations.HiddenStationsDto.Entry
import com.waveskein.domain.model.HiddenStations
import java.io.IOException
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Test

class CachedHiddenStationRepositoryTest {
    private val clock = MutableClock(Instant.parse("2026-12-24T12:00:00Z"))
    private var requests = 0
    private var answer: () -> HiddenStationsDto = {
        HiddenStationsDto(listOf(Entry(" A ", "station"), Entry("b", "logo"), Entry("c", "something new")))
    }
    private val api = object : HiddenStationsApi {
        override suspend fun load(): HiddenStationsDto {
            requests++
            return answer()
        }
    }
    private val storage = InMemoryPreferences()
    private val builtIn = HiddenStations(stationIds = setOf("built-in"))
    private val expected = HiddenStations(stationIds = setOf("a"), logoIds = setOf("b"))

    @Test
    fun `list is received once a day`() = runTest {
        val repository = createRepository()
        assertEquals(builtIn, repository.hidden.first())

        repeat(2) { repository.refreshIfOld() }
        assertEquals(expected, repository.hidden.first())
        assertEquals(1, requests)

        clock.now += Duration.ofDays(1)
        repository.refreshIfOld()
        assertEquals(2, requests)
    }

    @Test
    fun `network error keeps the old list and is retried at once`() = runTest {
        val repository = createRepository()
        repository.refreshIfOld()
        clock.now += Duration.ofDays(1)

        answer = { throw IOException() }
        repeat(2) { repository.refreshIfOld() }

        assertEquals(expected, repository.hidden.first())
        assertEquals(3, requests)
    }

    @Test
    fun `damaged answer keeps the old list for a day`() = runTest {
        val repository = createRepository()
        repository.refreshIfOld()
        clock.now += Duration.ofDays(1)

        answer = { throw SerializationException() }
        repeat(2) { repository.refreshIfOld() }

        assertEquals(expected, repository.hidden.first())
        assertEquals(2, requests)
    }

    @Test
    fun `after an update both lists work until the next answer`() = runTest {
        createRepository().refreshIfOld()

        val updated = createRepository(appVersion = 2)
        assertEquals(expected + builtIn, updated.hidden.first())

        updated.refreshIfOld()
        assertEquals(expected, updated.hidden.first())
        assertEquals(2, requests)
    }

    private fun createRepository(appVersion: Int = 1) = CachedHiddenStationRepository(
        api,
        storage,
        BuiltInHiddenStations(appVersion) { builtIn },
        clock,
    )
}
