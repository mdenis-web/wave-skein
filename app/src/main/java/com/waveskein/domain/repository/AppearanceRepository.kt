package com.waveskein.domain.repository

import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import kotlinx.coroutines.flow.StateFlow

/** Read at once, because the first frame already needs these values. */
interface AppearanceRepository {
    val theme: StateFlow<AppTheme>

    fun setTheme(theme: AppTheme)

    /** Whether the app turns together with a phone. */
    val isAutoRotated: StateFlow<Boolean>

    fun setAutoRotated(isAutoRotated: Boolean)

    /** The user can also change it in the system settings, so it is read again every time. */
    fun language(): AppLanguage

    fun setLanguage(language: AppLanguage)
}
