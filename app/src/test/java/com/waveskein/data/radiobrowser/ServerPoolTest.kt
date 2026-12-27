package com.waveskein.data.radiobrowser

import com.waveskein.InMemoryPreferences
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class ServerPoolTest {
    private val api = FakeApi().apply { serverNames = null }
    private val store = ServerListStore(InMemoryPreferences())
    private val asked = mutableListOf<String>()

    @Test
    fun `a quick server is the only one asked`() = runTest {
        saveServers()

        assertEquals(A, createPool().ask { delay(0.9.seconds) }.getOrThrow())
        assertEquals(listOf(A), asked)
    }

    @Test
    fun `a stuck server is overtaken, cancelled and asked last next time`() = runTest {
        saveServers()
        val pool = createPool()
        var isCancelled = false

        val winner = pool.ask { host ->
            if (host == A) {
                try {
                    awaitCancellation()
                } catch (e: CancellationException) {
                    isCancelled = true
                    throw e
                }
            }
        }

        assertEquals(B, winner.getOrThrow())
        assertEquals(1_000, currentTime)
        assertTrue(isCancelled)
        runCurrent()
        assertEquals(listOf(B, C, A), store.read())
    }

    @Test
    fun `a slow server still wins when the others are worse`() = runTest {
        saveServers()

        val winner = createPool().ask { host -> if (host == A) delay(5.seconds) else awaitCancellation() }

        assertEquals(A, winner.getOrThrow())
        assertEquals(listOf(A, B, C), asked)
        assertEquals(5_000, currentTime)
    }

    @Test
    fun `a blocked server is replaced at once`() = runTest {
        saveServers()

        val winner = createPool().ask { host -> if (host == A) throw IOException() }

        assertEquals(B, winner.getOrThrow())
        assertEquals(0, currentTime)
    }

    @Test
    fun `a failure of one server does not stop the others`() = runTest {
        saveServers()

        val winner = createPool().ask { host ->
            delay(2.5.seconds)
            if (host != B) throw IOException()
        }

        assertEquals(B, winner.getOrThrow())
    }

    @Test
    fun `a rejected request is not repeated`() = runTest {
        saveServers()

        assertTrue(createPool().ask { throw httpError(400) }.isFailure)
        assertEquals(listOf(A), asked)
    }

    @Test
    fun `a server that refuses to serve is replaced`() = runTest {
        saveServers()

        assertEquals(C, createPool().ask { if (it != C) throw httpError(if (it == A) 403 else 429) }.getOrThrow())
    }

    @Test
    fun `without a race the next server is asked only after a failure`() = runTest {
        saveServers()

        val winner = createPool().ask(raceDelay = null) { host ->
            delay(5.seconds)
            if (host == A) throw IOException()
        }

        assertEquals(B, winner.getOrThrow())
        assertEquals(10_000, currentTime)
        assertEquals(listOf(A, B), asked)
    }

    @Test
    fun `built-in servers are used at once when nothing is saved`() = runTest {
        api.serversDelay = 60.seconds

        assertTrue(createPool().ask {}.getOrThrow() in BUILT_IN)
        assertEquals(0, currentTime)
    }

    @Test
    fun `the list is refreshed once through the server that works`() = runTest {
        saveServers()
        api.serverNames = listOf(B, "x1.api.radio-browser.info", "evil.example.com")
        val pool = createPool()

        repeat(2) {
            pool.ask { host -> if (host == A) throw IOException() }
            runCurrent()
        }

        assertEquals(listOf("https://$B/json/servers"), api.serverUrls)
        // The working server stays first, removed ones are gone, built-in ones stay in reserve.
        assertEquals(listOf(B, "x1.api.radio-browser.info"), store.read().filter { it !in BUILT_IN })
        assertEquals(B, store.read().first())
        assertTrue(store.read().containsAll(BUILT_IN))
    }

    @Test
    fun `when all servers fail the list is asked at the common address`() = runTest {
        saveServers()
        api.serverNames = listOf("x1.api.radio-browser.info")
        val pool = createPool()

        assertTrue(pool.ask { throw IOException() }.isFailure)
        runCurrent()

        assertEquals(listOf("https://all.api.radio-browser.info/json/servers"), api.serverUrls)
        assertTrue("x1.api.radio-browser.info" in store.read())
    }

    @Test
    fun `the next start begins with the server that worked`() = runTest {
        saveServers()
        createPool().ask { host -> if (host == A) throw IOException() }
        runCurrent()
        asked.clear()

        createPool().ask {}

        assertEquals(listOf(B), asked)
    }

    private suspend fun saveServers() = store.save(listOf(A, B, C))

    private fun TestScope.createPool() = ServerPool(api, store, backgroundScope)

    private suspend fun ServerPool.ask(block: suspend (host: String) -> Unit): Result<String> =
        ask(raceDelay = 1.seconds, block)

    private suspend fun ServerPool.ask(raceDelay: Duration?, block: suspend (host: String) -> Unit): Result<String> =
        request(raceDelay) { baseUrl ->
            val host = baseUrl.removePrefix("https://")
            asked += host
            block(host)
            host
        }

    private fun httpError(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))

    private companion object {
        const val A = "a.api.radio-browser.info"
        const val B = "b.api.radio-browser.info"
        const val C = "c.api.radio-browser.info"
        val BUILT_IN = listOf("de1", "fi1", "at1").map { "$it.api.radio-browser.info" }
    }
}
