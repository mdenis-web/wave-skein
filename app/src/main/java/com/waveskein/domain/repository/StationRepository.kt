package com.waveskein.domain.repository

import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery

interface StationRepository {
    /** Returns working stations from the online directory. The first [page] is 0. */
    suspend fun search(query: StationQuery, page: Int): Result<StationPage>

    /** Runs the query on the stations saved on the device by earlier searches. */
    suspend fun searchSaved(query: StationQuery): List<Station>

    /** Tells the directory that the station was started. A failure must not affect playback. */
    suspend fun reportClick(stationId: String)
}
