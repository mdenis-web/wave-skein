package com.waveskein.data.appearance

import android.app.LocaleManager
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.repository.AppearanceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_THEME = "theme"
private const val KEY_LANGUAGE = "language"
private const val KEY_AUTO_ROTATION = "auto_rotation"

/** The backup rules refer to the file by its name. */
private fun Context.appearancePreferences() = getSharedPreferences("appearance", Context.MODE_PRIVATE)

/** Android 13 and newer keep the language of each app themselves. */
@Singleton
class AppearanceStore @Inject constructor(@param:ApplicationContext private val context: Context) :
    AppearanceRepository {
    private val preferences = context.appearancePreferences()

    private val mutableTheme = MutableStateFlow(
        AppTheme.entries.find { it.name == preferences.getString(KEY_THEME, null) } ?: AppTheme.SYSTEM,
    )
    override val theme: StateFlow<AppTheme> = mutableTheme.asStateFlow()

    override fun setTheme(theme: AppTheme) {
        preferences.edit { putString(KEY_THEME, theme.name) }
        mutableTheme.value = theme
        applyThemeToLaunchWindow()
    }

    /** The system draws the launch window before the app starts, so it must know the theme. */
    fun applyThemeToLaunchWindow() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val mode = when (theme.value) {
            AppTheme.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            AppTheme.LIGHT -> UiModeManager.MODE_NIGHT_NO
            AppTheme.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
    }

    private val mutableIsAutoRotated = MutableStateFlow(preferences.getBoolean(KEY_AUTO_ROTATION, false))
    override val isAutoRotated: StateFlow<Boolean> = mutableIsAutoRotated.asStateFlow()

    override fun setAutoRotated(isAutoRotated: Boolean) {
        preferences.edit { putBoolean(KEY_AUTO_ROTATION, isAutoRotated) }
        mutableIsAutoRotated.value = isAutoRotated
    }

    override fun language(): AppLanguage {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) "" else locales[0].language
        } else {
            preferences.getString(KEY_LANGUAGE, null).orEmpty()
        }
        return AppLanguage.entries.find { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    override fun setLanguage(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                LocaleList.forLanguageTags(language.tag)
        } else {
            preferences.edit { putString(KEY_LANGUAGE, language.tag) }
        }
    }
}

/** Gives an activity or a service the language chosen in the app. Needed only before Android 13. */
fun Context.withAppLanguage(): Context {
    val isKeptBySystem = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val tag = if (isKeptBySystem) "" else appearancePreferences().getString(KEY_LANGUAGE, null).orEmpty()
    if (tag.isEmpty()) return this
    val change = Configuration().apply {
        // Zero means "keep the system value". The default of one would cancel the large text setting.
        fontScale = 0f
        setLocales(LocaleList.forLanguageTags(tag))
    }
    return createConfigurationContext(change)
}
