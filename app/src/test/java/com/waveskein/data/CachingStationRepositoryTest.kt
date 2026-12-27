package com.waveskein.data

import com.waveskein.data.catalogcopy.CatalogCopy
import com.waveskein.data.catalogcopy.FakeCatalogCopyApi
import com.waveskein.data.catalogcopy.FakeCatalogCopyDao
import com.waveskein.data.local.CachedStationDao
import com.waveskein.data.local.CachedStationEntity
import com.waveskein.data.local.CatalogCopyEntity
import com.waveskein.data.local.FavoriteDao
import com.waveskein.data.local.FavoriteEntity
import com.waveskein.data.local.StationFields
import com.waveskein.data.local.toFields
import com.waveskein.data.radiobrowser.FakeApi
import com.waveskein.data.radiobrowser.RadioBrowserSource
import com.waveskein.data.radiobrowser.createServerPool
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.repository.FakeHiddenStationRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CachingStationRepositoryTest {
    private val now = Instant.parse("2026-12-24T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val api = FakeApi()
    private val copy = FakeCatalogCopyDao()
    private val cache = FakeCache()
    private val favorites = FakeFavoriteDao()
    private val hidden = FakeHiddenStationRepository()
    private val repository = CachingStationRepository(
        source = RadioBrowserSource(api, createServerPool(api)),
        cache = cache,
        catalogCopy = CatalogCopy(FakeCatalogCopyApi(), copy, CoroutineScope(Dispatchers.Unconfined), clock),
        favorites = favorites,
        hiddenStations = hidden,
        clock = clock,
    )

    @Test
    fun `found stations are saved and refresh favorites`() = runTest {
        repository.search(StationQuery(), page = 0)

        assertEquals(listOf("a"), cache.rows.map { it.station.id })
        assertEquals(listOf("a"), favorites.updated.map { it.id })
    }

    @Test
    fun `old stations are removed only after a successful search`() = runTest {
        cache.rows = listOf(saved(Station("old", "Old", "http://old"), savedAt = now - Duration.ofDays(2)))

        api.failingSearches = 3
        repository.search(StationQuery(), page = 0)
        assertEquals(listOf("old"), cache.rows.map { it.station.id })

        repository.search(StationQuery(), page = 0)
        assertEquals(listOf("a"), cache.rows.map { it.station.id })
    }

    @Test
    fun `saved stations follow the same query`() = runTest {
        cache.rows = listOf(
            saved(Station("a", "Радио Джаз", "http://a", tags = listOf("jazz"), bitrateKbps = 64)),
            saved(Station("b", "Джаз FM", "http://b", tags = listOf("jazz"), bitrateKbps = 320)),
            saved(Station("c", "Джаз и рок", "http://c", tags = listOf("rock"))),
            saved(Station("d", "Rock", "http://d", tags = listOf("jazz"))),
        )
        val query = StationQuery(" джаз ", StationSort.BEST_QUALITY, StationFilter(genres = setOf("jazz", "blues")))

        assertEquals(listOf("b", "a"), repository.searchSaved(query).map { it.id })
        assertEquals(4, repository.searchSaved(StationQuery()).size)
    }

    @Test
    fun `offline search adds the copy, prefers recent stations and leaves out hidden ones`() = runTest {
        fun inCopy(id: String, name: String) = CatalogCopyEntity(Station(id, name, "http://$id").toFields(), 0)
        cache.rows = listOf(saved(Station("a", "New name", "http://a")))
        copy.rows = listOf(inCopy("a", "Old name"), inCopy("b", "Name B"), inCopy("c", "Name C"), inCopy("d", "Jazz"))
        hidden.hidden.value = HiddenStations(stationIds = setOf("c"))

        assertEquals(listOf("New name", "Name B"), repository.searchOffline(StationQuery("name")).map { it.name })
        assertEquals(listOf("New name"), repository.searchSaved(StationQuery("name")).map { it.name })
    }

    @Test
    fun `hidden stations and logos are not in saved stations`() = runTest {
        cache.rows = listOf(
            saved(Station("a", "A", "http://a", faviconUrl = "http://a/logo")),
            saved(Station("b", "B", "http://b", faviconUrl = "http://b/logo")),
        )
        hidden.hidden.value = HiddenStations(stationIds = setOf("a"), logoIds = setOf("b"))

        assertEquals(listOf(Station("b", "B", "http://b")), repository.searchSaved(StationQuery()))
    }

    private fun saved(station: Station, savedAt: Instant = now) =
        CachedStationEntity(station.toFields(), savedAt.toEpochMilli())
}

private class FakeCache : CachedStationDao {
    var rows = emptyList<CachedStationEntity>()

    override suspend fun getAll() = rows

    override suspend fun upsert(stations: List<CachedStationEntity>) {
        rows = rows + stations
    }

    override suspend fun deleteSavedBefore(timeMs: Long) {
        rows = rows.filter { it.savedAtMs >= timeMs }
    }

    override suspend fun clear() {
        rows = emptyList()
    }

    override suspend fun sizeBytes() = 0L
}

private class FakeFavoriteDao : FavoriteDao {
    var updated = emptyList<StationFields>()

    override fun observe() = flowOf(emptyList<FavoriteEntity>())

    override suspend fun getAll() = emptyList<FavoriteEntity>()

    override suspend fun find(id: String) = null

    override suspend fun insertNew(favorites: List<FavoriteEntity>) = emptyList<Long>()

    override suspend fun insert(favorite: FavoriteEntity) = Unit

    override suspend fun delete(id: String) = 0

    override suspend fun update(stations: List<StationFields>) {
        updated = stations
    }
}
