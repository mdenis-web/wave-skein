package com.waveskein.domain.usecase

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.player.ShownStations
import com.waveskein.domain.repository.FakeFavoriteRepository
import com.waveskein.domain.repository.StationRepository
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FindNeighborStationTest {
    private val favorites = FakeFavoriteRepository()
    private val shown = ShownStations()
    private val saved = mutableListOf<Station>()
    private val find = FindNeighborStation(favorites, shown, SavedStations(saved))

    @Test
    fun `three favorites are switched in a circle`() = runTest {
        addFavorites("a", "b", "c")
        shown.stations = stations("x", "y")

        assertEquals("b", find("a", isNext = true)?.id)
        assertEquals("a", find("c", isNext = true)?.id)
        assertEquals("c", find("a", isNext = false)?.id)
        assertEquals("a", find("b", isNext = false)?.id)
    }

    @Test
    fun `station out of the list leads to its first or last station`() = runTest {
        addFavorites("a", "b", "c")

        assertEquals("a", find("x", isNext = true)?.id)
        assertEquals("c", find("x", isNext = false)?.id)
    }

    @Test
    fun `two favorites are not enough so the catalog is used`() = runTest {
        addFavorites("a", "b")
        shown.stations = stations("x", "y", "z")

        assertEquals("y", find("x", isNext = true)?.id)
    }

    @Test
    fun `saved stations are used when the catalog was not opened`() = runTest {
        saved += stations("s", "t")

        assertEquals("t", find("s", isNext = true)?.id)
    }

    @Test
    fun `nothing to switch to`() = runTest {
        assertEquals(null, find("a", isNext = true))
        shown.stations = stations("a")
        assertEquals(null, find("a", isNext = false))
    }

    private suspend fun addFavorites(vararg ids: String) = favorites.add(
        ids.mapIndexed { index, id -> Favorite(station(id), Instant.ofEpochSecond(100L - index)) },
    )

    private fun stations(vararg ids: String) = ids.map(::station)

    private fun station(id: String) = Station(id, name = id, streamUrl = "http://$id")
}

private class SavedStations(private val saved: List<Station>) : StationRepository {
    override suspend fun search(query: StationQuery, page: Int) = Result.success(StationPage(emptyList(), false))

    override suspend fun searchSaved(query: StationQuery) = saved

    override suspend fun searchOffline(query: StationQuery) = saved

    override suspend fun updateOfflineCopy() = false

    override suspend fun reportClick(stationId: String) = Unit
}
