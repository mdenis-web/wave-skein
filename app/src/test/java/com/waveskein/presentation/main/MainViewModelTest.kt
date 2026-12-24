package com.waveskein.presentation.main

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.FavoriteRepository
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

        override fun stop() = Unit
    }
    private val favorites = object : FavoriteRepository {
        override val favorites = MutableStateFlow(emptyList<Station>())

        override suspend fun toggle(station: Station) {
            favorites.value = if (station in favorites.value) emptyList() else listOf(station)
        }
    }
    private val station = Station(id = "a", name = "Jazz", streamUrl = "http://a")
    private val errors = ErrorReporter()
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

    private fun createViewModel() = MainViewModel(player, { isOnline }, favorites, errors)
}
