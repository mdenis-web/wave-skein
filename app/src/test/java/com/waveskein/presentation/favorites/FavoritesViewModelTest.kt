package com.waveskein.presentation.favorites

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.FakeFavoriteRepository
import com.waveskein.domain.repository.FavoritesTransfer
import com.waveskein.domain.repository.ImportResult
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import com.waveskein.domain.repository.WrongFileException
import com.waveskein.domain.usecase.PlayStation
import java.io.IOException
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val first = Favorite(Station("a", "Jazz", "http://a"), Instant.ofEpochMilli(3))
    private val second = Favorite(Station("b", "Rock", "http://b"), Instant.ofEpochMilli(2))
    private val third = Favorite(Station("c", "News", "http://c"), Instant.ofEpochMilli(1))
    private val favorites = FakeFavoriteRepository()
    private val transfer = FakeTransfer()
    private val errors = ErrorReporter()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `undo returns every removed station to its place`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onRemove(first.station)
        viewModel.onRemove(second.station)
        advanceUntilIdle()
        assertEquals(listOf("c"), ids())
        val notice = FavoritesNotice.Removed(listOf(first, second))
        assertEquals(notice, viewModel.notice.value)

        viewModel.onUndo(notice)
        advanceUntilIdle()

        assertEquals(listOf("a", "b", "c"), ids())
        assertNull(viewModel.notice.value)
    }

    @Test
    fun `stations removed before a closed notice are not returned`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onRemove(first.station)
        advanceUntilIdle()
        viewModel.onNoticeDismiss(FavoritesNotice.Removed(listOf(first)))

        viewModel.onRemove(second.station)
        advanceUntilIdle()

        assertEquals(FavoritesNotice.Removed(listOf(second)), viewModel.notice.value)
    }

    @Test
    fun `closing an old notice keeps the new one`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onRemove(first.station)
        advanceUntilIdle()
        val old = checkNotNull(viewModel.notice.value)
        viewModel.onRemove(second.station)
        advanceUntilIdle()

        viewModel.onNoticeDismiss(old)

        assertEquals(FavoritesNotice.Removed(listOf(first, second)), viewModel.notice.value)
    }

    @Test
    fun `results of export and import are shown`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onExport("file")
        advanceUntilIdle()
        assertEquals(FavoritesNotice.Exported(3), viewModel.notice.value)

        viewModel.onImport("file")
        advanceUntilIdle()
        assertEquals(FavoritesNotice.Imported(ImportResult(1, 2, 0)), viewModel.notice.value)
    }

    @Test
    fun `file errors are reported`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        transfer.failure = IOException()
        viewModel.onExport("file")
        advanceUntilIdle()
        assertEquals(AppError.EXPORT_FAILED, errors.errors.first())

        viewModel.onImport("file")
        advanceUntilIdle()
        assertEquals(AppError.IMPORT_FAILED, errors.errors.first())

        transfer.failure = WrongFileException("wrong")
        viewModel.onImport("file")
        advanceUntilIdle()
        assertEquals(AppError.IMPORT_WRONG_FILE, errors.errors.first())
        assertNull(viewModel.notice.value)
    }

    private suspend fun ids() = favorites.favorites.first().map { it.id }

    private suspend fun TestScope.createViewModel(): FavoritesViewModel {
        favorites.add(listOf(first, second, third))
        val viewModel = FavoritesViewModel(
            favorites = favorites,
            transfer = transfer,
            playStation = PlayStation(NoPlayer, NoStations),
            errors = errors,
            player = NoPlayer,
            stationFailures = NoFailures,
            clock = Clock.systemUTC(),
        )
        advanceUntilIdle()
        return viewModel
    }
}

private class FakeTransfer : FavoritesTransfer {
    var failure: Exception? = null

    override suspend fun exportTo(fileUri: String) = failure?.let { Result.failure(it) } ?: Result.success(3)

    override suspend fun importFrom(fileUri: String) =
        failure?.let { Result.failure(it) } ?: Result.success(ImportResult(1, 2, 0))
}

private object NoPlayer : RadioPlayer {
    override val state = MutableStateFlow(PlaybackState())

    override fun play(station: Station) = Unit

    override fun togglePlayback() = Unit

    override fun stop() = Unit
}

private object NoStations : StationRepository {
    override suspend fun search(query: StationQuery, page: Int) = Result.success(StationPage(emptyList(), false))

    override suspend fun searchSaved(query: StationQuery) = emptyList<Station>()

    override suspend fun searchOffline(query: StationQuery) = searchSaved(query)

    override suspend fun updateOfflineCopy() = false

    override suspend fun reportClick(stationId: String) = Unit
}

private object NoFailures : StationFailureRepository {
    override val failures = MutableStateFlow(emptyMap<String, StationFailure>())

    override suspend fun recordFailure(stationId: String) = Unit

    override suspend fun recordSuccess(stationId: String) = Unit

    override suspend fun clear() = Unit
}
