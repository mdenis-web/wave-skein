package com.waveskein

import android.app.Application
import com.waveskein.data.appearance.AppearanceStore
import com.waveskein.data.crashlog.saveCrashes
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class WaveSkeinApp : Application() {
    @Inject
    lateinit var appearance: AppearanceStore

    override fun onCreate() {
        saveCrashes(this)
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        // The system does not know the theme that came from a backup.
        appearance.applyThemeToLaunchWindow()
    }
}
