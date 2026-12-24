package com.waveskein.domain.model

import java.time.Duration
import java.time.Instant

/** The stations to mark, out of failures by station id. */
fun Map<String, StationFailure>.unavailableIds(now: Instant): Set<String> = filterValues { it.isUnavailable(now) }.keys

/** How many times in a row the station did not start on this device. */
data class StationFailure(val count: Int, val lastFailure: Instant) {
    fun isUnavailable(now: Instant): Boolean = count >= FAILURES_TO_MARK && !isExpired(now)

    fun isExpired(now: Instant): Boolean = Duration.between(lastFailure, now) >= LIFETIME

    companion object {
        const val FAILURES_TO_MARK = 2
        val LIFETIME: Duration = Duration.ofDays(1)

        /** Adds a failure at [now]. An expired [previous] failure is not counted. */
        fun next(previous: StationFailure?, now: Instant): StationFailure {
            val count = previous?.takeUnless { it.isExpired(now) }?.count ?: 0
            return StationFailure(count + 1, now)
        }
    }
}
