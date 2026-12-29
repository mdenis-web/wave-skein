package com.waveskein.presentation.settings

import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.AlertVoice
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.repository.AlertVoiceRepository
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.FakeErrorLogRepository
import com.waveskein.domain.repository.SearchHistoryRepository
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
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val alertVoices = FakeAlertVoice()
    private val cache = FakeCacheRepository()
    private val history = FakeHistory()
    private val errorLog = FakeErrorLogRepository()
    private val viewModel by lazy {
        SettingsViewModel(FakeAppearance(), alertVoices, cache, history, errorLog, { true }, ErrorReporter())
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `clearing the cache keeps the search history`() = runTest(dispatcher) {
        viewModel.onOpen()
        advanceUntilIdle()
        assertEquals(100L, viewModel.cacheBytes.value)

        viewModel.onClearCache()
        advanceUntilIdle()

        assertEquals(0L, viewModel.cacheBytes.value)
        assertEquals(SettingsNotice.CACHE_CLEARED, viewModel.notice.value)
        assertEquals(listOf("jazz"), history.queries.value)

        viewModel.onNoticeDismiss()
        assertEquals(null, viewModel.notice.value)
    }

    @Test
    fun `the voice alert can be turned off`() = runTest(dispatcher) {
        backgroundScope.launch { viewModel.alertVoice.collect {} }
        runCurrent()
        assertEquals(AlertVoice.FEMALE, viewModel.alertVoice.value)

        viewModel.onAlertVoiceChange(AlertVoice.OFF)
        runCurrent()

        assertEquals(AlertVoice.OFF, viewModel.alertVoice.value)
    }

    @Test
    fun `the app turns with the phone only after it is allowed`() {
        assertEquals(false, viewModel.isAutoRotated.value)

        viewModel.onAutoRotatedChange(true)

        assertEquals(true, viewModel.isAutoRotated.value)
    }

    @Test
    fun `clearing the search history keeps the cache`() = runTest(dispatcher) {
        backgroundScope.launch { viewModel.hasHistory.collect {} }
        runCurrent()
        assertEquals(true, viewModel.hasHistory.value)

        viewModel.onClearHistory()
        runCurrent()

        assertEquals(false, viewModel.hasHistory.value)
        assertEquals(SettingsNotice.HISTORY_CLEARED, viewModel.notice.value)
        assertEquals(100L, cache.sizeBytes())
    }

    @Test
    fun `errors from a written report do not get into the next one`() = runTest(dispatcher) {
        errorLog.add("STATION_UNAVAILABLE", "a")
        assertEquals(1, viewModel.lastErrors().size)

        viewModel.onReportTaken()
        runCurrent()

        assertEquals(0, viewModel.lastErrors().size)
    }
}

private class FakeAlertVoice : AlertVoiceRepository {
    override val voice = MutableStateFlow(AlertVoice.FEMALE)

    override suspend fun setVoice(voice: AlertVoice) {
        this.voice.value = voice
    }
}

private class FakeCacheRepository : CacheRepository {
    private var bytes = 100L

    override suspend fun sizeBytes() = bytes

    override suspend fun clear() {
        bytes = 0
    }
}

private class FakeHistory : SearchHistoryRepository {
    override val queries = MutableStateFlow(listOf("jazz"))

    override suspend fun add(query: String) = Unit

    override suspend fun remove(query: String) = Unit

    override suspend fun clear() {
        queries.value = emptyList()
    }
}

private class FakeAppearance : AppearanceRepository {
    override val theme = MutableStateFlow(AppTheme.SYSTEM)

    override fun setTheme(theme: AppTheme) {
        this.theme.value = theme
    }

    override val isAutoRotated = MutableStateFlow(false)

    override fun setAutoRotated(isAutoRotated: Boolean) {
        this.isAutoRotated.value = isAutoRotated
    }

    override fun language() = AppLanguage.SYSTEM

    override fun setLanguage(language: AppLanguage) = Unit
}
