package com.waveskein.domain.repository

import com.waveskein.domain.model.Station

interface StationRepository {
    /** Returns working stations, the most popular first. A blank [name] or a null [codec] is not applied. */
    suspend fun search(name: String, codec: String?): Result<List<Station>>

    /** The same as [search], but only among the stations saved on the device by earlier searches. */
    suspend fun searchSaved(name: String, codec: String?): List<Station>

    /** Tells the directory that the station was started. A failure must not affect playback. */
    suspend fun reportClick(stationId: String)
}
