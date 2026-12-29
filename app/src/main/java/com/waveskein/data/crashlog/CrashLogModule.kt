package com.waveskein.data.crashlog

import android.content.Context
import com.waveskein.BuildConfig
import com.waveskein.domain.repository.CrashLogRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Singleton

private const val APP_VERSION = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

/** The folder is never backed up. */
private fun crashFile(context: Context) = CrashFile(File(context.noBackupFilesDir, "crashes.json"), Clock.systemUTC())

/** Called before Hilt is ready, so that its own failures are saved too. */
fun saveCrashes(context: Context) {
    val system = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler(CrashHandler(crashFile(context), APP_VERSION, system))
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CrashLogModule {
    @Binds
    abstract fun crashLogRepository(implementation: DeviceCrashLogRepository): CrashLogRepository

    companion object {
        @Provides
        @Singleton
        fun file(@ApplicationContext context: Context): CrashFile = crashFile(context)

        @Provides
        fun processExits(@ApplicationContext context: Context): ProcessExits = SystemProcessExits(context, APP_VERSION)
    }
}
