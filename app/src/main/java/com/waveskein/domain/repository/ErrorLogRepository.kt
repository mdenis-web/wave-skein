package com.waveskein.domain.repository

import java.time.Instant

/** [type] is a constant name, and it never contains anything the user typed. */
data class ErrorRecord(val time: Instant, val type: String, val stationId: String? = null)

/** The last errors, kept on this device for a report that the user may send. */
interface ErrorLogRepository {
    /** The last error comes first. */
    suspend fun getAll(): List<ErrorRecord>

    /** The same error of the same station replaces the older one. */
    suspend fun add(type: String, stationId: String?)

    suspend fun clear()
}
