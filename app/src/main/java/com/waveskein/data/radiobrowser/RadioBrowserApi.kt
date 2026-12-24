package com.waveskein.data.radiobrowser

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

/** The directory has several equal servers, so each call receives a full URL. */
interface RadioBrowserApi {
    @GET
    suspend fun servers(@Url url: String): List<ServerDto>

    @GET
    suspend fun search(
        @Url url: String,
        @Query("name") name: String?,
        @Query("codec") codec: String?,
        @Query("limit") limit: Int,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
    ): List<StationDto>

    @GET
    suspend fun reportClick(@Url url: String): JsonElement
}

@Serializable
data class ServerDto(val name: String)

@Serializable
data class StationDto(
    @SerialName("stationuuid") val id: String,
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved") val resolvedUrl: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    @SerialName("countrycode") val countryCode: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val hls: Int = 0,
    @SerialName("clickcount") val clickCount: Int = 0,
)
