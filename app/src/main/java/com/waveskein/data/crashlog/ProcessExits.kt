package com.waveskein.data.crashlog

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import com.waveskein.domain.repository.CrashRecord
import java.io.IOException
import java.time.Instant
import timber.log.Timber

/** Ends of the app that it cannot notice itself. */
fun interface ProcessExits {
    fun after(timeMs: Long): List<CrashRecord>
}

/** Android 11 and newer remember freezes and crashes of native code. Older versions tell nothing. */
class SystemProcessExits(private val context: Context, private val appVersion: String) : ProcessExits {
    override fun after(timeMs: Long): List<CrashRecord> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        // The version that crashed before an update is unknown.
        val updatedAtMs = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        return context.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(null, 0, 0)
            .filter { it.timestamp > maxOf(timeMs, updatedAtMs) }
            .mapNotNull { toRecord(it) }
    }

    /** The description from the system is left out, because it may contain a message. */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun toRecord(exit: ApplicationExitInfo): CrashRecord? {
        val (type, place) = when (exit.reason) {
            ApplicationExitInfo.REASON_ANR -> "ANR" to exit.mainThread()
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE_CRASH" to ""
            else -> return null
        }
        return CrashRecord(Instant.ofEpochMilli(exit.timestamp), appVersion, type, place)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun ApplicationExitInfo.mainThread(): String = try {
        traceInputStream?.bufferedReader()?.useLines { it.mainThreadLines() }.orEmpty()
    } catch (e: IOException) {
        Timber.w(e, "Could not read the trace")
        ""
    }
}

private const val MAX_LINES = 40

/** Takes only lines of code: the system file also describes the device and other threads. */
internal fun Sequence<String>.mainThreadLines(): String = dropWhile { !it.startsWith("\"main\"") }
    .takeWhile { it.isNotBlank() }
    .map(String::trim)
    .filter { it.startsWith("at ") }
    .take(MAX_LINES)
    .joinToString("\n") { "    $it" }
