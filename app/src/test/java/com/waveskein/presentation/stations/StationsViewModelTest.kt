package com.waveskein.presentation.stations

import com.waveskein.core.error.AppError
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.StationRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
    private val station = Station("a", "Jazz", "http://a", "", "MP3", 128, isHls = false)
    private val repository = FakeRepository(station)
    private val player = FakePlayer()
    private val network = NetworkMonitor { isOnline }
    private var isOnline = true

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
    fun `typing sends only the last name`() = runTest(dispatcher) {
        val viewModel = startViewModel()

        listOf("j", "ja", "jazz").forEach {
            viewModel.onNameChange(it)
            advanceTimeBy(100)
        }
        advanceUntilIdle()

        assertEquals(listOf("", "jazz"), repository.names)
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

    private fun TestScope.startViewModel(): StationsViewModel {
        val viewModel = StationsViewModel(repository, player, network)
        backgroundScope.launch { viewModel.stations.collect {} }
        advanceTimeBy(1)
        advanceUntilIdle()
        return viewModel
    }
}

private class FakeRepository(station: Station) : StationRepository {
    var result = Result.success(listOf(station))
    val names = mutableListOf<String>()
    val clicks = mutableListOf<String>()

    override suspend fun search(name: String, codec: String?): Result<List<Station>> {
        names += name
        return result
    }

    override suspend fun reportClick(stationId: String) {
        clicks += stationId
    }
}

private class FakePlayer : RadioPlayer {
    override val state = MutableStateFlow(PlaybackState())
    var lastStation: Station? = null

    override fun play(station: Station) {
        lastStation = station
    }

    override fun togglePlayback() = Unit
}
