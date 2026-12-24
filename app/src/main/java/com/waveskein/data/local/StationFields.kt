package com.waveskein.data.local

import androidx.room.TypeConverter
import com.waveskein.domain.model.Station

/** Station columns shared by the tables that keep a copy of a station. */
data class StationFields(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String,
    val country: String,
    val countryCode: String,
    val languages: List<String>,
    val tags: List<String>,
    val codec: String,
    val bitrateKbps: Int,
    val isHls: Boolean,
    val clickCount: Int,
) {
    fun toDomain() = Station(
        id = id,
        name = name,
        streamUrl = streamUrl,
        faviconUrl = faviconUrl,
        country = country,
        countryCode = countryCode,
        languages = languages,
        tags = tags,
        codec = codec,
        bitrateKbps = bitrateKbps,
        isHls = isHls,
        clickCount = clickCount,
    )
}

fun Station.toFields() = StationFields(
    id = id,
    name = name,
    streamUrl = streamUrl,
    faviconUrl = faviconUrl,
    country = country,
    countryCode = countryCode,
    languages = languages,
    tags = tags,
    codec = codec,
    bitrateKbps = bitrateKbps,
    isHls = isHls,
    clickCount = clickCount,
)

/** The directory separates values with commas, so a value never contains one. */
class ListConverter {
    @TypeConverter
    fun toText(values: List<String>): String = values.joinToString(",")

    @TypeConverter
    fun toList(text: String): List<String> = if (text.isEmpty()) emptyList() else text.split(",")
}
