package com.waveskein.data.favoritesfile

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.WrongFileException
import java.time.DateTimeException
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The text of an exported file. Raise [VERSION] when older versions of the app can no longer read it.
 * A new field of a saved station must be added here too, see "Saved data" in `AGENTS.md`.
 */
internal object FavoritesFileFormat {
    private const val FORMAT = "waveskein-favorites"
    private const val VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(favorites: List<Favorite>): String =
        json.encodeToString(FileContent(FORMAT, VERSION, favorites.map { it.toStored() }))

    /** The file may come from anyone, so every station is checked. */
    fun decode(text: String, now: Instant): Decoded {
        val content = try {
            json.decodeFromString<FileContent>(text.removePrefix("\uFEFF"))
        } catch (e: SerializationException) {
            throw WrongFileException("Not a favorites file", e)
        }
        if (content.format != FORMAT || content.version > VERSION) {
            throw WrongFileException("Unsupported file: ${content.format} ${content.version}")
        }
        val valid = content.stations.mapNotNull { it.toDomain(now) }
        return Decoded(valid.distinctBy { it.station.id }, skipped = content.stations.size - valid.size)
    }

    data class Decoded(val favorites: List<Favorite>, val skipped: Int)

    @Serializable
    private data class FileContent(val format: String, val version: Int, val stations: List<StoredStation>)

    @Serializable
    private data class StoredStation(
        val id: String = "",
        val name: String = "",
        val streamUrl: String = "",
        val faviconUrl: String = "",
        val country: String = "",
        val countryCode: String = "",
        val languages: List<String> = emptyList(),
        val tags: List<String> = emptyList(),
        val codec: String = "",
        val bitrateKbps: Int = 0,
        val isHls: Boolean = false,
        val addedAt: String = "",
    ) {
        fun toDomain(now: Instant): Favorite? {
            if (id.isBlank() || name.isBlank() || !streamUrl.isWebAddress()) return null
            val station = Station(
                id = id,
                name = name,
                streamUrl = streamUrl,
                faviconUrl = faviconUrl.takeIf { it.isWebAddress() }.orEmpty(),
                country = country,
                countryCode = countryCode,
                languages = languages.splitByComma(),
                tags = tags.splitByComma(),
                codec = codec,
                bitrateKbps = bitrateKbps.coerceAtLeast(0),
                isHls = isHls,
            )
            return Favorite(station, addedAt.toInstant()?.coerceIn(Instant.EPOCH, now) ?: now)
        }
    }

    private fun Favorite.toStored() = StoredStation(
        id = station.id,
        name = station.name,
        streamUrl = station.streamUrl,
        faviconUrl = station.faviconUrl,
        country = station.country,
        countryCode = station.countryCode,
        languages = station.languages,
        tags = station.tags,
        codec = station.codec,
        bitrateKbps = station.bitrateKbps,
        isHls = station.isHls,
        addedAt = addedAt.toString(),
    )

    private fun String.isWebAddress() =
        startsWith("https://", ignoreCase = true) || startsWith("http://", ignoreCase = true)

    /** The database keeps lists as text separated by commas. */
    private fun List<String>.splitByComma() = flatMap { it.split(",") }.map(String::trim).filter(String::isNotEmpty)

    private fun String.toInstant(): Instant? = try {
        Instant.parse(this)
    } catch (_: DateTimeException) {
        null
    }
}
