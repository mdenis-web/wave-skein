package com.waveskein.data.radiobrowser

import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserSourceTest {
    private val api = FakeApi()
    private val source = RadioBrowserSource(api, ServerPool(api))

    @Test
    fun `moves to the next server when one fails`() = runTest {
        api.failingSearches = 2

        val result = source.search(StationQuery(), page = 0)

        assertEquals(listOf("a"), result.getOrThrow().stations.map { it.id })
        assertEquals(3, api.searchUrls.distinct().size)
    }

    @Test
    fun `gives up after three servers`() = runTest {
        api.failingSearches = 10

        assertTrue(source.search(StationQuery(), page = 0).isFailure)
        assertEquals(3, api.searchUrls.size)
    }

    @Test
    fun `uses fallback servers when discovery fails`() = runTest {
        api.serverNames = null

        assertTrue(source.search(StationQuery(), page = 0).isSuccess)
        assertTrue(api.searchUrls.single().matches(Regex("""https://(de1|de2|fi1|at1)\.api\.radio-browser\.info/.*""")))
    }

    @Test
    fun `ignores servers outside the directory domain`() = runTest {
        api.serverNames = listOf("evil.example.com", "x1.api.radio-browser.info")

        source.search(StationQuery(), page = 0)

        assertEquals("https://x1.api.radio-browser.info/json/stations/search", api.searchUrls.single())
    }

    @Test
    fun `popular stations are requested by pages`() = runTest {
        api.answer = { List(it.limit) { index -> StationDto(id = "$index", url = "http://a") } }

        val page = source.search(StationQuery(name = "  "), page = 2).getOrThrow()

        val request = api.requests.single()
        assertEquals(mapOf("tagExact" to "true", "order" to "clickcount", "reverse" to "true"), request.parameters)
        assertEquals(50, request.limit)
        assertEquals(100, request.offset)
        assertTrue(page.hasMore)
    }

    @Test
    fun `random selection has no next page`() = runTest {
        api.answer = { List(it.limit) { index -> StationDto(id = "$index", url = "http://a") } }

        val page = source.search(StationQuery(sort = StationSort.RANDOM), page = 0).getOrThrow()

        assertEquals(100, page.stations.size)
        assertFalse(page.hasMore)
    }

    @Test
    fun `single values are checked by the directory`() = runTest {
        val filter = StationFilter(setOf("german"), setOf("DE"), setOf("jazz"))

        source.search(StationQuery("radio", filter = filter), page = 0)

        val sent = api.requests.single().parameters
        assertEquals("radio", sent["name"])
        assertEquals(listOf("german", "DE", "jazz"), listOf("language", "countrycode", "tag").map(sent::get))
    }

    @Test
    fun `several values are requested one by one and merged`() = runTest {
        val german = StationDto("a", url = "http://a", countryCode = "DE", tags = "jazz", clickCount = 1)
        val french = StationDto("b", url = "http://b", countryCode = "FR", tags = "blues", clickCount = 5)
        val rock = StationDto("c", url = "http://c", countryCode = "FR", tags = "rock", clickCount = 9)
        api.answer = { if (it.parameters["countrycode"] == "DE") listOf(german) else listOf(french, rock, french) }
        val filter = StationFilter(countryCodes = setOf("DE", "FR"), genres = setOf("jazz", "blues"))

        val page = source.search(StationQuery(filter = filter), page = 0).getOrThrow()

        assertEquals(setOf("DE", "FR"), api.requests.map { it.parameters["countrycode"] }.toSet())
        assertTrue(api.requests.none { "tag" in it.parameters })
        assertEquals(listOf("b", "a"), page.stations.map { it.id })
        assertFalse(page.hasMore)
    }

    @Test
    fun `search fails when one of several values fails`() = runTest {
        api.answer = { if (it.parameters["countrycode"] == "DE") throw IOException() else emptyList() }
        val filter = StationFilter(countryCodes = setOf("DE", "FR"))

        assertTrue(source.search(StationQuery(filter = filter), page = 0).isFailure)
    }

    @Test
    fun `best quality leaves out television streams`() = runTest {
        source.search(StationQuery(sort = StationSort.BEST_QUALITY), page = 0)

        assertEquals("1536", api.requests.single().parameters["bitrateMax"])
    }

    @Test
    fun `bitrate in bits is converted`() {
        assertEquals(128, StationDto(id = "a", url = "http://a", bitrate = 128_000).toStation()?.bitrateKbps)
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
    class Request(val parameters: Map<String, String>, val limit: Int, val offset: Int)

    var serverNames: List<String>? = (1..5).map { "s$it.api.radio-browser.info" }
    var failingSearches = 0
    var answer: (Request) -> List<StationDto> = { listOf(StationDto(id = "a", url = "http://a")) }
    val searchUrls = mutableListOf<String>()
    val requests = mutableListOf<Request>()

    override suspend fun servers(url: String) = serverNames?.map(::ServerDto) ?: throw IOException()

    override suspend fun search(
        url: String,
        parameters: Map<String, String>,
        limit: Int,
        offset: Int,
        hideBroken: Boolean,
    ): List<StationDto> {
        searchUrls += url
        if (searchUrls.size <= failingSearches) throw IOException()
        return answer(Request(parameters, limit, offset).also { requests += it })
    }

    override suspend fun reportClick(url: String): JsonElement = JsonNull
}
