package com.waveskein.presentation.stations

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.player.ShownStations
import com.waveskein.domain.repository.CatalogSettingsRepository
import com.waveskein.domain.repository.FakeFavoriteRepository
import com.waveskein.domain.repository.FakeHiddenStationRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import com.waveskein.domain.usecase.PlayStation
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StationsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val station = Station(id = "a", name = "Jazz", streamUrl = "http://a", codec = "MP3")
    private val repository = FakeRepository(station)
    private val player = FakePlayer()
    private val failures = FakeFailures()
    private val favorites = FakeFavoriteRepository()
    private val errors = ErrorReporter()
    private val network = NetworkMonitor { isOnline }
    private var isOnline = true
    private val now = Instant.parse("2026-12-24T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val settings = FakeSettings()
    private val shownStations = ShownStations()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed request can be repeated`() = runTest(dispatcher) {
        repository.result = Result.failure(IOException())
        val viewModel = startViewModel()
        assertEquals(StationsUiState.Failed(AppError.DIRECTORY_UNAVAILABLE), viewModel.stations.value)

        repository.result = Result.success(listOf(station))
        viewModel.onRetry()
        advanceUntilIdle()

        assertEquals(StationsUiState.Loaded(listOf(station)), viewModel.stations.value)
    }

    @Test
    fun `saved sort and filter are used from the first request`() = runTest(dispatcher) {
        val filter = StationFilter(genres = setOf("jazz"))
        settings.settings = CatalogSettings(StationSort.RANDOM, filter)

        val viewModel = startViewModel()

        assertEquals(listOf(StationQuery(sort = StationSort.RANDOM, filter = filter) to 0), repository.requests)
        assertEquals(StationSort.RANDOM, viewModel.query.value.sort)
    }

    @Test
    fun `search, sort and filter work together and only the last two are remembered`() = runTest(dispatcher) {
        val filter = StationFilter(countryCodes = setOf("DE"))
        val viewModel = startViewModel()

        viewModel.onSearch(" jazz ")
        viewModel.onSortChange(StationSort.BEST_QUALITY)
        viewModel.onFilterChange(filter)
        advanceUntilIdle()

        assertEquals(StationQuery("jazz", StationSort.BEST_QUALITY, filter) to 0, repository.requests.last())
        assertEquals(CatalogSettings(StationSort.BEST_QUALITY, filter), settings.settings)

        viewModel.onReset()
        advanceUntilIdle()
        assertEquals(StationQuery(sort = StationSort.BEST_QUALITY), viewModel.query.value)
    }

    @Test
    fun `next page is added without repeated stations`() = runTest(dispatcher) {
        val next = station.copy(id = "b")
        repository.hasMore = true
        val viewModel = startViewModel()

        repository.result = Result.success(listOf(station, next))
        repository.hasMore = false
        viewModel.onNextPage()
        advanceUntilIdle()

        assertEquals(StationsUiState.Loaded(listOf(station, next), pageCount = 2), viewModel.stations.value)
        assertEquals(listOf(0, 1), repository.requests.map { it.second })
    }

    @Test
    fun `failed next page keeps the list and can be repeated`() = runTest(dispatcher) {
        repository.hasMore = true
        val viewModel = startViewModel()

        repository.result = Result.failure(IOException())
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(StationsUiState.Loaded(listOf(station), nextPage = NextPage.FAILED), viewModel.stations.value)

        repository.result = Result.success(emptyList())
        repository.hasMore = false
        viewModel.onNextPage()
        advanceUntilIdle()
        assertEquals(StationsUiState.Loaded(listOf(station), pageCount = 2), viewModel.stations.value)
    }

    @Test
    fun `failure after an empty page is not shown as an empty result`() = runTest(dispatcher) {
        repository.result = Result.success(emptyList())
        repository.hasMore = true
        val viewModel = startViewModel()

        repository.result = Result.failure(IOException())
        viewModel.onNextPage()
        advanceUntilIdle()

        assertEquals(StationsUiState.Failed(AppError.DIRECTORY_UNAVAILABLE), viewModel.stations.value)
    }

    @Test
    fun `playing a station reports a click`() = runTest(dispatcher) {
        val viewModel = startViewModel()

        viewModel.onPlay(station)
        advanceUntilIdle()

        assertEquals(station, player.lastStation)
        assertEquals(listOf("a"), repository.clicks)
    }

    @Test
    fun `offline failure is reported as no connection`() = runTest(dispatcher) {
        isOnline = false
        repository.result = Result.failure(IOException())

        assertEquals(StationsUiState.Failed(AppError.NO_CONNECTION), startViewModel().stations.value)
    }

    @Test
    fun `unavailable station moves to the end when the list loads`() = runTest(dispatcher) {
        val working = station.copy(id = "b")
        repository.result = Result.success(listOf(station, working))
        failures.failures.value = mapOf("a" to StationFailure(2, now))

        val expected = StationsUiState.Loaded(listOf(working, station), unavailableIds = setOf("a"))
        assertEquals(expected, startViewModel().stations.value)
    }

    @Test
    fun `station is marked in place while the list is open`() = runTest(dispatcher) {
        val working = station.copy(id = "b")
        repository.result = Result.success(listOf(station, working))
        val viewModel = startViewModel()

        failures.failures.value = mapOf("a" to StationFailure(2, now))
        advanceUntilIdle()

        val expected = StationsUiState.Loaded(listOf(station, working), unavailableIds = setOf("a"))
        assertEquals(expected, viewModel.stations.value)
    }

    @Test
    fun `saved stations are shown when the directory is not available`() = runTest(dispatcher) {
        isOnline = false
        repository.result = Result.failure(IOException())
        repository.saved = listOf(station)

        assertEquals(StationsUiState.Loaded(listOf(station)), startViewModel().stations.value)
        assertEquals(AppError.NO_CONNECTION, errors.errors.first())
    }

    @Test
    fun `start list opens from saved stations before the answer`() = runTest(dispatcher) {
        val fresh = station.copy(id = "b")
        repository.saved = listOf(station)
        repository.result = Result.success(listOf(fresh))
        repository.delayMs = 1_000
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.stations.collect {} }

        advanceTimeBy(500)
        assertEquals(StationsUiState.Loaded(listOf(station)), viewModel.stations.value)

        advanceUntilIdle()
        assertEquals(StationsUiState.Loaded(listOf(fresh)), viewModel.stations.value)
    }

    @Test
    fun `the copy is shown when the directory keeps silent and gives way to its answer`() = runTest(dispatcher) {
        val fromCopy = station.copy(id = "b")
        repository.copy = listOf(fromCopy)
        repository.delayMs = 10_000
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.stations.collect {} }

        advanceTimeBy(2_900)
        assertEquals(StationsUiState.Loading, viewModel.stations.value)
        advanceTimeBy(200)
        assertEquals(StationsUiState.Loaded(listOf(fromCopy)), viewModel.stations.value)

        advanceUntilIdle()
        assertEquals(StationsUiState.Loaded(listOf(station)), viewModel.stations.value)
    }

    @Test
    fun `stations from the copy are not shuffled again when the directory fails`() = runTest(dispatcher) {
        val shown = listOf(station.copy(id = "b"), station.copy(id = "c"))
        settings.settings = CatalogSettings(StationSort.RANDOM)
        repository.result = Result.failure(IOException())
        repository.copy = shown
        repository.delayMs = 10_000
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.stations.collect {} }
        advanceTimeBy(3_100)

        repository.copy = shown.reversed()
        advanceUntilIdle()

        assertEquals(StationsUiState.Loaded(shown), viewModel.stations.value)
        assertEquals(AppError.DIRECTORY_UNAVAILABLE, errors.errors.first())
    }

    @Test
    fun `the first copy is downloaded when the directory is not available`() = runTest(dispatcher) {
        repository.result = Result.failure(IOException())
        repository.copyToDownload = listOf(station)

        assertEquals(StationsUiState.Loaded(listOf(station)), startViewModel().stations.value)
        assertEquals(AppError.DIRECTORY_UNAVAILABLE, errors.errors.first())
    }

    @Test
    fun `saved stations are on the screen while the copy is downloaded`() = runTest(dispatcher) {
        val fromCopy = station.copy(id = "b")
        repository.result = Result.failure(IOException())
        repository.saved = listOf(station)
        repository.copyToDownload = listOf(fromCopy)
        repository.delayMs = 1_000
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.stations.collect {} }

        advanceTimeBy(1_500)
        assertEquals(StationsUiState.Loaded(listOf(station)), viewModel.stations.value)

        advanceUntilIdle()
        assertEquals(StationsUiState.Loaded(listOf(station, fromCopy)), viewModel.stations.value)
    }

    @Test
    fun `refresh keeps the list on the screen`() = runTest(dispatcher) {
        val viewModel = startViewModel()
        repository.delayMs = 1_000

        viewModel.onRefresh()
        advanceTimeBy(500)
        assertEquals(true, viewModel.isRefreshing.value)
        assertEquals(StationsUiState.Loaded(listOf(station)), viewModel.stations.value)

        advanceUntilIdle()
        assertEquals(false, viewModel.isRefreshing.value)
    }

    @Test
    fun `favorite is marked in the list`() = runTest(dispatcher) {
        val viewModel = startViewModel()

        viewModel.onFavoriteClick(station)
        advanceUntilIdle()

        assertEquals(StationsUiState.Loaded(listOf(station), favoriteIds = setOf("a")), viewModel.stations.value)
    }

    @Test
    fun `station hidden later disappears from the list`() = runTest(dispatcher) {
        val viewModel = startViewModel()

        hidden.hidden.value = HiddenStations(stationIds = setOf("a"))
        advanceUntilIdle()

        assertEquals(StationsUiState.Loaded(emptyList()), viewModel.stations.value)
    }

    @Test
    fun `shown stations are remembered for switching`() = runTest(dispatcher) {
        startViewModel()

        assertEquals(listOf(station), shownStations.stations)
    }

    private val hidden = FakeHiddenStationRepository()

    private fun createViewModel() = StationsViewModel(
        loader = StationLoader(repository, failures, hidden, network, errors, clock),
        settings = settings,
        favorites = favorites,
        stationFailures = failures,
        playStation = PlayStation(player, repository),
        shownStations = shownStations,
        clock = clock,
        player = player,
    )

    private fun TestScope.startViewModel(): StationsViewModel {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.stations.collect {} }
        advanceTimeBy(1)
        advanceUntilIdle()
        return viewModel
    }
}

private class FakeRepository(station: Station) : StationRepository {
    var result = Result.success(listOf(station))
    var saved = emptyList<Station>()
    var copy = emptyList<Station>()
    var copyToDownload = emptyList<Station>()
    var delayMs = 0L
    var hasMore = false
    val requests = mutableListOf<Pair<StationQuery, Int>>()
    val clicks = mutableListOf<String>()

    override suspend fun search(query: StationQuery, page: Int): Result<StationPage> {
        requests += query to page
        delay(delayMs)
        return result.map { StationPage(it, hasMore) }
    }

    override suspend fun searchSaved(query: StationQuery) = saved

    override suspend fun searchOffline(query: StationQuery) = saved + copy

    override suspend fun updateOfflineCopy(): Boolean {
        delay(delayMs)
        copy = copy + copyToDownload
        return copyToDownload.isNotEmpty()
    }

    override suspend fun reportClick(stationId: String) {
        clicks += stationId
    }
}

private class FakeSettings : CatalogSettingsRepository {
    var settings = CatalogSettings()

    override suspend fun load() = settings

    override suspend fun save(settings: CatalogSettings) {
        this.settings = settings
    }
}

private class FakeFailures : StationFailureRepository {
    override val failures = MutableStateFlow(emptyMap<String, StationFailure>())

    override suspend fun recordFailure(stationId: String) = Unit

    override suspend fun recordSuccess(stationId: String) = Unit

    override suspend fun clear() = Unit
}

private class FakePlayer : RadioPlayer {
    override val state = MutableStateFlow(PlaybackState())
    var lastStation: Station? = null

    override fun play(station: Station) {
        lastStation = station
    }

    override fun togglePlayback() = Unit

    override fun stop() = Unit
}
