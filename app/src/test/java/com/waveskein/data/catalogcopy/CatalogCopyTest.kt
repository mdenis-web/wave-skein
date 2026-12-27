package com.waveskein.data.catalogcopy

import com.waveskein.MutableClock
import com.waveskein.data.local.CatalogCopyDao
import com.waveskein.data.local.CatalogCopyEntity
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogCopyTest {
    private val clock = MutableClock(Instant.parse("2026-12-27T12:00:00Z"))
    private val dao = FakeCatalogCopyDao()
    private val api = FakeCatalogCopyApi()
    private val downloads: Job = SupervisorJob()

    @Test
    fun `the first copy is downloaded and then used for a week`() = runTest {
        val copy = createCopy()

        assertTrue(copy.update())
        val station = copy.getAll().single()
        assertEquals("a", station.id)
        assertEquals("http://a", station.streamUrl)
        assertEquals(listOf("jazz", "blues"), station.tags)

        clock.now += Duration.ofDays(6)
        assertFalse(copy.update())
        assertEquals(1, api.requests)
    }

    @Test
    fun `an old copy is replaced without waiting`() = runTest {
        val copy = createCopy()
        copy.update()
        clock.now += Duration.ofDays(7)
        val gate = CompletableDeferred<Unit>().also { api.gate = it }
        api.answer = { gzip("""{"stationuuid":"b","url":"http://b"}""") }

        assertFalse(copy.update())
        assertEquals(listOf("a"), copy.getAll().map { it.id })

        gate.complete(Unit)
        awaitDownloads()
        assertEquals(listOf("b"), copy.getAll().map { it.id })
    }

    @Test
    fun `a damaged line is skipped`() = runTest {
        api.answer = { gzip("{oops\n$STATION\n" + """{"stationuuid":"no address"}""") }
        val copy = createCopy()

        assertTrue(copy.update())
        assertEquals(listOf("a"), copy.getAll().map { it.id })
    }

    @Test
    fun `a broken file keeps the old copy`() = runTest {
        val copy = createCopy()
        copy.update()
        clock.now += Duration.ofDays(8)

        val cutOff = gzip(STATION).let { it.copyOf(it.size / 2) }
        listOf(cutOff, "<html>".toByteArray(), gzip("")).forEach { broken ->
            api.answer = { broken }
            copy.update()
            awaitDownloads()
            assertEquals(listOf("a"), copy.getAll().map { it.id })
            clock.now += Duration.ofMinutes(1)
        }
        assertEquals(4, api.requests)
    }

    @Test
    fun `a failed download is not repeated at once`() = runTest {
        api.answer = { throw IOException() }
        val copy = createCopy()

        repeat(2) { assertFalse(copy.update()) }
        assertEquals(1, api.requests)

        clock.now += Duration.ofMinutes(1)
        api.answer = { gzip(STATION) }
        assertTrue(copy.update())
    }

    @Test
    fun `a cancelled search does not stop the download and the next one joins it`() = runTest {
        val gate = CompletableDeferred<Unit>().also { api.gate = it }
        val copy = createCopy()
        val cancelled = launch { copy.update() }
        runCurrent()
        cancelled.cancel()

        val next = async { copy.update() }
        runCurrent()
        gate.complete(Unit)

        assertTrue(next.await())
        assertEquals(1, api.requests)
    }

    private fun TestScope.createCopy() =
        CatalogCopy(api, dao, CoroutineScope(backgroundScope.coroutineContext + downloads), clock)

    private suspend fun awaitDownloads() = downloads.job.children.toList().joinAll()
}

private const val STATION = """{"stationuuid":"a","name":"Jazz","url_resolved":"http://a","tags":"jazz,blues"}"""

private fun gzip(text: String): ByteArray =
    ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.toByteArray()) } }.toByteArray()

internal class FakeCatalogCopyApi : CatalogCopyApi {
    var answer: () -> ByteArray = { gzip(STATION) }
    var gate: CompletableDeferred<Unit>? = null

    @Volatile
    var requests = 0

    override suspend fun load(): ResponseBody {
        requests++
        gate?.await()
        return answer().toResponseBody()
    }
}

internal class FakeCatalogCopyDao : CatalogCopyDao {
    var rows = emptyList<CatalogCopyEntity>()

    override suspend fun getAll() = rows

    override suspend fun savedAtMs() = rows.maxOfOrNull { it.savedAtMs }

    override suspend fun insert(stations: List<CatalogCopyEntity>) {
        rows = rows + stations
    }

    override suspend fun clear() {
        rows = emptyList()
    }

    override suspend fun sizeBytes() = 0L
}
