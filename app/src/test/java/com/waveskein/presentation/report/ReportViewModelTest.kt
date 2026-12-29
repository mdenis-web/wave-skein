package com.waveskein.presentation.report

import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.repository.CrashRecord
import com.waveskein.domain.repository.FakeCrashLogRepository
import com.waveskein.domain.repository.FakeErrorLogRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val errorLog = FakeErrorLogRepository()
    private val crashLog = FakeCrashLogRepository(listOf(CrashRecord(Instant.EPOCH, "1.0 (1)", "ANR", "")))
    private val viewModel by lazy { ReportViewModel(errorLog, crashLog, ErrorReporter()) }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a report is offered once after a crash`() = runTest(dispatcher) {
        viewModel.checkCrashes()
        runCurrent()
        assertEquals(true, viewModel.isOffered.value)

        viewModel.onOfferClose()
        viewModel.checkCrashes()
        runCurrent()
        assertEquals(false, viewModel.isOffered.value)
    }

    @Test
    fun `records from a written report do not get into the next one`() = runTest(dispatcher) {
        errorLog.add("STATION_UNAVAILABLE", "a")
        assertEquals(1, viewModel.lastErrors().size)
        assertEquals(1, viewModel.lastCrashes().size)

        viewModel.onReportTaken()
        runCurrent()

        assertEquals(0, viewModel.lastErrors().size)
        assertEquals(0, viewModel.lastCrashes().size)
    }
}
