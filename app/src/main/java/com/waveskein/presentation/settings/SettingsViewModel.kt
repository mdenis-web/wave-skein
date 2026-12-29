package com.waveskein.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.AlertVoice
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.repository.AlertVoiceRepository
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.ErrorRecord
import com.waveskein.domain.repository.SearchHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SettingsNotice { CACHE_CLEARED, HISTORY_CLEARED }

/** One function for each action on the screen. */
@Suppress("TooManyFunctions")
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appearance: AppearanceRepository,
    private val alertVoices: AlertVoiceRepository,
    private val cache: CacheRepository,
    private val history: SearchHistoryRepository,
    private val errorLog: ErrorLogRepository,
    private val network: NetworkMonitor,
    private val errors: ErrorReporter,
) : ViewModel() {
    val theme: StateFlow<AppTheme> = appearance.theme

    val isAutoRotated: StateFlow<Boolean> = appearance.isAutoRotated

    val alertVoice: StateFlow<AlertVoice> = alertVoices.voice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), AlertVoice.FEMALE)

    val hasHistory: StateFlow<Boolean> = history.queries
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    /** Null until it is measured. */
    private val mutableCacheBytes = MutableStateFlow<Long?>(null)
    val cacheBytes: StateFlow<Long?> = mutableCacheBytes.asStateFlow()

    private val mutableNotice = MutableStateFlow<SettingsNotice?>(null)
    val notice: StateFlow<SettingsNotice?> = mutableNotice.asStateFlow()

    fun onOpen() {
        viewModelScope.launch { mutableCacheBytes.value = cache.sizeBytes() }
    }

    fun onThemeChange(theme: AppTheme) = appearance.setTheme(theme)

    fun onAutoRotatedChange(isAutoRotated: Boolean) = appearance.setAutoRotated(isAutoRotated)

    fun language(): AppLanguage = appearance.language()

    fun onLanguageChange(language: AppLanguage) = appearance.setLanguage(language)

    fun onAlertVoiceChange(voice: AlertVoice) {
        viewModelScope.launch { alertVoices.setVoice(voice) }
    }

    val isOnline: Boolean get() = network.isOnline()

    fun onClearCache() {
        viewModelScope.launch {
            cache.clear()
            mutableCacheBytes.value = cache.sizeBytes()
            mutableNotice.value = SettingsNotice.CACHE_CLEARED
        }
    }

    fun onClearHistory() {
        viewModelScope.launch {
            history.clear()
            mutableNotice.value = SettingsNotice.HISTORY_CLEARED
        }
    }

    fun onNoticeDismiss() {
        mutableNotice.value = null
    }

    suspend fun lastErrors(): List<ErrorRecord> = errorLog.getAll()

    /** The errors are in the letter now, and the next one must not repeat them. */
    fun onReportTaken() {
        viewModelScope.launch { errorLog.clear() }
    }

    /** The device has no app that can open a link. */
    fun onLinkFailed() = errors.report(AppError.NO_APP_FOR_LINK)
}
