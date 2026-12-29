package com.waveskein.domain.repository

import java.time.Instant

/** [place] has exception types and lines of code. It never has messages: they may contain addresses and queries. */
data class CrashRecord(val time: Instant, val appVersion: String, val type: String, val place: String)

/** Why the app closed by itself, kept on this device for a report that the user may send. */
interface CrashLogRepository {
    /** The last crash comes first. */
    suspend fun getAll(): List<CrashRecord>

    /** True when the app has crashed since the last call, so the user is asked about each crash only once. */
    suspend fun takeNew(): Boolean

    suspend fun clear()
}
