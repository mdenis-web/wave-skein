package com.waveskein.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.NoHiddenStations
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val cacheDatabase = Room.inMemoryDatabaseBuilder(context, CacheDatabase::class.java).build()
    private val favoritesDatabase = Room.inMemoryDatabaseBuilder(context, FavoritesDatabase::class.java).build()
    private val clock = TickingClock()
    private val jazz = Station(
        id = "a",
        name = "Jazz",
        streamUrl = "http://a",
        languages = listOf("english", "german"),
        tags = emptyList(),
        isHls = true,
        clickCount = 5,
    )
    private val rock = Station(id = "b", name = "Rock", streamUrl = "http://b", clickCount = 9)

    @After
    fun tearDown() {
        cacheDatabase.close()
        favoritesDatabase.close()
    }

    @Test
    fun favoriteIsAddedRefreshedAndRemoved() = runTest {
        val dao = favoritesDatabase.favorites()
        val repository = RoomFavoriteRepository(dao, clock, NoHiddenStations)
        repository.toggle(rock)
        repository.toggle(jazz)
        assertEquals(listOf(jazz, rock), repository.favorites.first())

        val moved = jazz.copy(streamUrl = "http://new")
        dao.update(listOf(moved.toFields(), jazz.copy(id = "unknown").toFields()))
        assertEquals(listOf(moved, rock), repository.favorites.first())

        repository.toggle(moved)
        assertEquals(listOf(rock), repository.favorites.first())
    }

    @Test
    fun removedFavoriteReturnsToItsPlace() = runTest {
        val repository = RoomFavoriteRepository(favoritesDatabase.favorites(), clock, NoHiddenStations)
        repository.toggle(rock)
        repository.toggle(jazz)

        val removed = checkNotNull(repository.remove(rock.id))
        assertEquals(listOf(jazz), repository.favorites.first())
        assertEquals(null, repository.remove(rock.id))

        assertEquals(1, repository.add(listOf(removed, Favorite(jazz.copy(name = "Other"), Instant.EPOCH))))
        assertEquals(listOf(jazz, rock), repository.favorites.first())
    }

    @Test
    fun cacheReturnsPopularStationsFirstAndForgetsOldOnes() = runTest {
        val dao = cacheDatabase.stations()
        dao.upsert(listOf(CachedStationEntity(jazz.toFields(), 1), CachedStationEntity(rock.toFields(), 1)))
        assertEquals(listOf(rock, jazz), dao.getAll().map { it.station.toDomain() })

        dao.upsert(listOf(CachedStationEntity(jazz.toFields(), 2)))
        dao.deleteSavedBefore(2)
        assertEquals(listOf(jazz), dao.getAll().map { it.station.toDomain() })
    }

    @Test
    fun newCatalogCopyReplacesTheOldOne() = runTest {
        val dao = cacheDatabase.catalogCopy()
        assertEquals(null, dao.savedAtMs())

        dao.replaceAll(listOf(CatalogCopyEntity(jazz.toFields(), 1)))
        dao.replaceAll(listOf(CatalogCopyEntity(rock.toFields(), 2)))

        assertEquals(listOf(rock), dao.getAll().map { it.station.toDomain() })
        assertEquals(2L, dao.savedAtMs())
        assertTrue(dao.sizeBytes() > 0)
    }

    @Test
    fun clearedCacheIsEmptyAndTakesNoSpace() = runTest {
        val dao = cacheDatabase.stations()
        assertEquals(0, dao.sizeBytes())
        dao.upsert(listOf(CachedStationEntity(jazz.toFields(), 1)))
        assertTrue(dao.sizeBytes() > 0)

        dao.clear()

        assertEquals(0, dao.sizeBytes())
        assertEquals(emptyList<CachedStationEntity>(), dao.getAll())
    }

    @Test
    fun searchHistoryKeepsTheLatestTenQueries() = runTest {
        val repository = RoomSearchHistoryRepository(cacheDatabase.searchHistory(), clock)
        (1..11).forEach { repository.add("query $it") }
        repository.add(" query 5 ")
        repository.add("  ")

        val queries = repository.queries.first()
        assertEquals(10, queries.size)
        assertEquals(listOf("query 5", "query 11", "query 10"), queries.take(3))

        repository.remove("query 5")
        assertEquals("query 11", repository.queries.first().first())

        repository.clear()
        assertEquals(emptyList<String>(), repository.queries.first())
    }
}

/** Every reading is one millisecond later than the previous one. */
private class TickingClock : Clock() {
    private var nowMs = 0L

    override fun instant(): Instant = Instant.ofEpochMilli(++nowMs)

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
