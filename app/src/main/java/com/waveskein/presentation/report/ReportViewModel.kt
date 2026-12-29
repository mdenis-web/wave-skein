package com.waveskein.presentation.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.repository.CrashLogRepository
import com.waveskein.domain.repository.CrashRecord
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.ErrorRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val errorLog: ErrorLogRepository,
    private val crashLog: CrashLogRepository,
    private val errors: ErrorReporter,
) : ViewModel() {
    private val mutableIsOffered = MutableStateFlow(false)

    /** The app crashed the last time, and the user has not been asked about it. */
    val isOffered: StateFlow<Boolean> = mutableIsOffered.asStateFlow()

    fun checkCrashes() {
        viewModelScope.launch { if (crashLog.takeNew()) mutableIsOffered.value = true }
    }

    fun onOfferClose() {
        mutableIsOffered.value = false
    }

    suspend fun lastErrors(): List<ErrorRecord> = errorLog.getAll()

    suspend fun lastCrashes(): List<CrashRecord> = crashLog.getAll()

    /** The records are in the letter now, and the next one must not repeat them. */
    fun onReportTaken() {
        viewModelScope.launch {
            errorLog.clear()
            crashLog.clear()
        }
    }

    /** The device has no app that can open a link. */
    fun onLinkFailed() = errors.report(AppError.NO_APP_FOR_LINK)
}
