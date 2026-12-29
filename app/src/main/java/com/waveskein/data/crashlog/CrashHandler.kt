package com.waveskein.data.crashlog

/** Saves where the app crashed, and then lets the system do what it always does. */
class CrashHandler(
    private val file: CrashFile,
    private val appVersion: String,
    private val next: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    // A failure here would hide the first one, and after OutOfMemoryError anything can fail.
    @Suppress("TooGenericExceptionCaught")
    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            file.add(error.javaClass.name, appVersion, error.place())
        } catch (e: Throwable) {
            error.addSuppressed(e)
        } finally {
            next?.uncaughtException(thread, error)
        }
    }
}

private const val MAX_CAUSES = 5
private const val MAX_LINES = 25

/** The usual stack trace without messages. The retrace tool can read it. */
internal fun Throwable.place(): String = generateSequence(this) { it.cause }
    .take(MAX_CAUSES)
    .joinToString("\nCaused by: ") { error ->
        val lines = error.stackTrace.take(MAX_LINES).map { "    at $it" }
        (listOf(error.javaClass.name) + lines).joinToString("\n")
    }
