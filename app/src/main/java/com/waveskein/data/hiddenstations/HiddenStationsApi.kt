package com.waveskein.data.hiddenstations

import com.waveskein.domain.model.HiddenStations
import kotlinx.serialization.Serializable
import retrofit2.http.GET

interface HiddenStationsApi {
    /** Published from docs/blocked-stations.json of this repository. */
    @GET("https://mdenis-web.github.io/wave-skein/blocked-stations.json")
    suspend fun load(): HiddenStationsDto
}

@Serializable
data class HiddenStationsDto(val stations: List<Entry>) {
    /** [hide] is "station" or "logo". A value added in the future is ignored. */
    @Serializable
    data class Entry(val id: String, val hide: String)

    fun toDomain() = HiddenStations(stationIds = idsOf("station"), logoIds = idsOf("logo"))

    private fun idsOf(kind: String) = stations.filter { it.hide == kind }.map { it.id.trim().lowercase() }.toSet()
}
