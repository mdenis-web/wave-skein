package com.waveskein.data.crashlog

import com.waveskein.domain.repository.CrashRecord
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

/** A plain file, because a crashing process has no time for coroutines and DataStore. */
class CrashFile(private val file: File, private val clock: Clock) {
    /** Without the crashes that are too old to help. */
    fun read(): Content = synchronized(LOCK) {
        val oldestMs = clock.millis() - MAX_AGE.toMillis()
        val content = try {
            if (file.exists()) Json.decodeFromString<Content>(file.readText()) else Content()
        } catch (e: IOException) {
            Timber.w(e, "Could not read the crash log")
            Content()
        } catch (e: SerializationException) {
            Timber.w(e, "The crash log is damaged")
            Content()
        }
        content.copy(crashes = content.crashes.filter { it.timeMs >= oldestMs })
    }

    /** Throws [IOException] when the file cannot be written. */
    fun update(change: (Content) -> Content) = synchronized(LOCK) {
        val content = change(read())
        val last = content.copy(crashes = content.crashes.sortedByDescending { it.timeMs }.take(MAX_CRASHES))
        // The process may die in the middle of writing, and the old file must survive that.
        val draft = File(file.path + ".new")
        draft.writeText(Json.encodeToString(last))
        Files.move(draft.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        Unit
    }

    fun add(type: String, appVersion: String, place: String) =
        update { it + listOf(CrashRecord(clock.instant(), appVersion, type, place)) }

    /** [exitsReadAtMs] is the time of the last exit that was already taken from the system. */
    @Serializable
    data class Content(val crashes: List<Crash> = emptyList(), val exitsReadAtMs: Long = 0) {
        operator fun plus(records: List<CrashRecord>) = copy(
            crashes = crashes + records.map { Crash(it.time.toEpochMilli(), it.appVersion, it.type, it.place) },
        )
    }

    @Serializable
    data class Crash(
        val timeMs: Long,
        val appVersion: String,
        val type: String,
        val place: String,
        val isShown: Boolean = false,
    ) {
        fun toRecord() = CrashRecord(Instant.ofEpochMilli(timeMs), appVersion, type, place)
    }

    private companion object {
        /** The crash handler and the repository use the same file through different objects. */
        val LOCK = Any()

        /** A letter with more of them would be too long. */
        const val MAX_CRASHES = 3
        val MAX_AGE: Duration = Duration.ofDays(30)
    }
}
