package com.waveskein.domain.repository

import com.waveskein.domain.model.StationFailure
import kotlinx.coroutines.flow.Flow

/** Remembers the stations that did not start on this device. */
interface StationFailureRepository {
    /** Failures by station id. */
    val failures: Flow<Map<String, StationFailure>>

    suspend fun recordFailure(stationId: String)

    suspend fun recordSuccess(stationId: String)

    suspend fun clear()
}
