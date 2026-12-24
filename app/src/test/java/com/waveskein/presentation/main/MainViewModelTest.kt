package com.waveskein.presentation.main

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
    }
    private val errors = ErrorReporter()
    private var isOnline = true

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed station shows a toast that closes itself`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        state.value = PlaybackState(stationId = "a", status = PlaybackState.Status.FAILED)
        runCurrent()
        assertEquals(listOf(AppError.STATION_UNAVAILABLE), viewModel.messages.value.toasts)

        advanceTimeBy(6_001)
        assertEquals(emptyList<AppError>(), viewModel.messages.value.toasts)
    }

    @Test
    fun `failure without internet is shown as no connection`() = runTest(dispatcher) {
        isOnline = false
        val viewModel = createViewModel()

        state.value = PlaybackState(stationId = "a", status = PlaybackState.Status.FAILED)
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

    private fun createViewModel() = MainViewModel(player, { isOnline }, errors)
}
