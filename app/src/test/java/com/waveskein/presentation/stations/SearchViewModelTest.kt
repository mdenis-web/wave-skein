package com.waveskein.presentation.stations

import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.repository.SearchHistoryRepository
import com.waveskein.domain.repository.StationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `suggestions start from three characters and do not repeat`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(SavedStations, EmptyHistory)
        backgroundScope.launch { viewModel.suggestions.collect {} }

        viewModel.onTextChange("ja ")
        advanceTimeBy(1)
        assertEquals(emptyList<String>(), viewModel.suggestions.value)

        viewModel.onTextChange("jaz")
        advanceTimeBy(1)
        assertEquals(List(8) { "Jazz $it" }, viewModel.suggestions.value)
    }
}

private object SavedStations : StationRepository {
    // Every name is there twice.
    private val stations = List(20) { Station("$it", "Jazz ${it / 2}", "http://$it") }

    override suspend fun search(query: StationQuery, page: Int): Result<StationPage> = error("Typing sent a request")

    override suspend fun searchSaved(query: StationQuery) = query.applyTo(stations)

    override suspend fun searchOffline(query: StationQuery) = searchSaved(query)

    override suspend fun updateOfflineCopy() = false

    override suspend fun reportClick(stationId: String) = Unit
}

private object EmptyHistory : SearchHistoryRepository {
    override val queries = MutableStateFlow(emptyList<String>())

    override suspend fun add(query: String) = Unit

    override suspend fun remove(query: String) = Unit

    override suspend fun clear() = Unit
}
