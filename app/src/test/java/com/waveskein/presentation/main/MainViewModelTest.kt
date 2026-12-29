package com.waveskein.presentation.main

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.DisclaimerRepository
import com.waveskein.domain.repository.FakeErrorLogRepository
import com.waveskein.domain.repository.FakeFavoriteRepository
import com.waveskein.domain.repository.FakeHiddenStationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val state = MutableStateFlow(PlaybackState())
    private val player = object : RadioPlayer {
        override val state = this@MainViewModelTest.state

        override fun play(station: Station) = Unit

        override fun togglePlayback() = Unit

        override fun stop() {
            state.value = PlaybackState()
        }
    }
    private val favorites = FakeFavoriteRepository()
    private val station = Station(id = "a", name = "Jazz", streamUrl = "http://a")
    private val errors = ErrorReporter()
    private val hidden = FakeHiddenStationRepository()
    private val errorLog = FakeErrorLogRepository()
    private val disclaimer = object : DisclaimerRepository {
        override val isAccepted = MutableStateFlow(false)

        override suspend fun accept() {
            isAccepted.value = true
        }
    }
    private var isOnline = true

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed station shows a toast until it is closed`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        state.value = PlaybackState(station, status = PlaybackState.Status.FAILED)
        runCurrent()
        assertEquals(listOf(AppError.STATION_UNAVAILABLE), viewModel.messages.value.toasts)

        viewModel.onDismiss(AppError.STATION_UNAVAILABLE)
        assertEquals(emptyList<AppError>(), viewModel.messages.value.toasts)
    }

    @Test
    fun `failure without internet is shown as no connection`() = runTest(dispatcher) {
        isOnline = false
        val viewModel = createViewModel()

        state.value = PlaybackState(station, status = PlaybackState.Status.FAILED)
        runCurrent()

        assertEquals(listOf(AppError.NO_CONNECTION), viewModel.messages.value.toasts)
    }

    @Test
    fun `critical error stays until it is closed`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        errors.report(AppError.PLAYER_UNAVAILABLE)
        advanceUntilIdle()
        assertEquals(AppError.PLAYER_UNAVAILABLE, viewModel.messages.value.critical)

        viewModel.onDismiss(AppError.PLAYER_UNAVAILABLE)
        assertEquals(null, viewModel.messages.value.critical)
    }

    @Test
    fun `current station is added to favorites`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.isFavorite.collect {} }
        state.value = PlaybackState(station)
        runCurrent()
        assertEquals(false, viewModel.isFavorite.value)

        viewModel.onFavoriteClick()
        runCurrent()

        assertEquals(true, viewModel.isFavorite.value)
    }

    @Test
    fun `playing station stops when it becomes hidden`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        state.value = PlaybackState(station)
        runCurrent()

        hidden.hidden.value = HiddenStations(stationIds = setOf("a"))
        runCurrent()

        assertEquals(null, state.value.station)
        assertEquals(listOf(AppError.STATION_HIDDEN), viewModel.messages.value.toasts)
    }

    @Test
    fun `station for adults left from an older version stops`() = runTest(dispatcher) {
        state.value = PlaybackState(station.copy(tags = listOf("xxx")))
        createViewModel()
        runCurrent()

        assertEquals(null, state.value.station)
    }

    @Test
    fun `errors are logged and only a station error has the station id`() = runTest(dispatcher) {
        createViewModel()

        state.value = PlaybackState(station, status = PlaybackState.Status.FAILED)
        runCurrent()
        errors.report(AppError.EXPORT_FAILED)
        runCurrent()

        assertEquals(
            listOf("EXPORT_FAILED" to null, "STATION_UNAVAILABLE" to "a"),
            errorLog.records.map { it.type to it.stationId },
        )
    }

    @Test
    fun `disclaimer is closed after consent`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertEquals(null, viewModel.isDisclaimerAccepted.value)
        runCurrent()
        assertEquals(false, viewModel.isDisclaimerAccepted.value)

        viewModel.onDisclaimerAccept()
        runCurrent()

        assertEquals(true, viewModel.isDisclaimerAccepted.value)
    }

    private fun createViewModel() = MainViewModel(player, { isOnline }, favorites, disclaimer, hidden, errorLog, errors)
}
