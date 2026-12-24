package com.waveskein.data.radiobrowser

import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserSourceTest {
    private val api = FakeApi()
    private val source = RadioBrowserSource(api, ServerPool(api))

    @Test
    fun `moves to the next server when one fails`() = runTest {
        api.failingSearches = 2

        val result = source.search(name = "", codec = null)

        assertEquals(listOf("a"), result.getOrThrow().map { it.id })
        assertEquals(3, api.searchUrls.distinct().size)
    }

    @Test
    fun `gives up after three servers`() = runTest {
        api.failingSearches = 10

        assertTrue(source.search(name = "", codec = null).isFailure)
        assertEquals(3, api.searchUrls.size)
    }

    @Test
    fun `uses fallback servers when discovery fails`() = runTest {
        api.serverNames = null

        assertTrue(source.search(name = "", codec = null).isSuccess)
        assertTrue(api.searchUrls.single().matches(Regex("""https://(de1|de2|fi1|at1)\.api\.radio-browser\.info/.*""")))
    }

    @Test
    fun `ignores servers outside the directory domain`() = runTest {
        api.serverNames = listOf("evil.example.com", "x1.api.radio-browser.info")

        source.search(name = "", codec = null)

        assertEquals("https://x1.api.radio-browser.info/json/stations/search", api.searchUrls.single())
    }

    @Test
    fun `blank name is not sent`() = runTest {
        source.search(name = "  ", codec = "AAC+")

        assertNull(api.lastName)
        assertEquals("AAC+", api.lastCodec)
    }

    @Test
    fun `station without a stream address is skipped`() {
        assertNull(StationDto(id = "a").toStation())
    }

    @Test
    fun `languages and tags are split`() {
        val station = StationDto(id = "a", url = "http://a", tags = "jazz, ,blues,jazz", language = "").toStation()

        assertEquals(listOf("jazz", "blues"), station?.tags)
        assertEquals(emptyList<String>(), station?.languages)
    }

    @Test
    fun `original address is used when the resolved one is empty`() {
        val station = StationDto(id = "a", name = " Jazz ", url = "http://jazz", codec = "UNKNOWN", hls = 1).toStation()

        assertEquals("http://jazz", station?.streamUrl)
        assertEquals("Jazz", station?.name)
        assertEquals("", station?.codec)
        assertEquals(true, station?.isHls)
    }
}

internal class FakeApi : RadioBrowserApi {
    var serverNames: List<String>? = (1..5).map { "s$it.api.radio-browser.info" }
    var failingSearches = 0
    val searchUrls = mutableListOf<String>()
    var lastName: String? = null
    var lastCodec: String? = null

    override suspend fun servers(url: String) = serverNames?.map(::ServerDto) ?: throw IOException()

    override suspend fun search(
        url: String,
        name: String?,
        codec: String?,
        limit: Int,
        order: String,
        reverse: Boolean,
        hideBroken: Boolean,
    ): List<StationDto> {
        searchUrls += url
        lastName = name
        lastCodec = codec
        if (searchUrls.size <= failingSearches) throw IOException()
        return listOf(StationDto(id = "a", url = "http://a"))
    }

    override suspend fun reportClick(url: String): JsonElement = JsonNull
}
