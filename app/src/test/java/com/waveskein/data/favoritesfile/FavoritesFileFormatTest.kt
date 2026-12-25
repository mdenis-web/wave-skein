package com.waveskein.data.favoritesfile

import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.WrongFileException
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FavoritesFileFormatTest {
    private val now = Instant.parse("2026-12-25T12:00:00Z")
    private val jazz = Station(
        id = "a",
        name = "Радио \"Джаз\"",
        streamUrl = "http://a",
        faviconUrl = "https://a/logo.png",
        country = "Germany",
        countryCode = "DE",
        languages = listOf("english", "german"),
        tags = listOf("jazz"),
        codec = "MP3",
        bitrateKbps = 128,
        isHls = true,
    )

    @Test
    fun `exported stations are read back`() {
        val favorites = listOf(
            Favorite(jazz, now.minusSeconds(5)),
            Favorite(Station("b", "Rock", "https://b"), now.minusSeconds(9)),
        )

        val decoded = FavoritesFileFormat.decode(FavoritesFileFormat.encode(favorites), now)

        assertEquals(FavoritesFileFormat.Decoded(favorites, skipped = 0), decoded)
    }

    @Test
    fun `stations without a name or a web address are skipped`() {
        val text = file(
            """{"id": "a", "name": "No address"}""",
            """{"id": "b", "name": "Local file", "streamUrl": "file:///data/secret"}""",
            """{"id": "c", "name": " ", "streamUrl": "http://c"}""",
            """{"name": "No id", "streamUrl": "http://d"}""",
            """{"id": "e", "name": "Good", "streamUrl": "HTTP://e"}""",
        )

        val decoded = FavoritesFileFormat.decode(text, now)

        assertEquals(listOf("e"), decoded.favorites.map { it.station.id })
        assertEquals(4, decoded.skipped)
    }

    @Test
    fun `doubtful values are corrected`() {
        val text = file(
            """{"id": "a", "name": "A", "streamUrl": "http://a", "faviconUrl": "content://x", "tags": ["jazz, ,rock"],
                "bitrateKbps": -5, "addedAt": "2099-01-01T00:00:00Z", "unknown": 1}""",
            """{"id": "a", "name": "Repeated", "streamUrl": "http://a"}""",
            """{"id": "b", "name": "B", "streamUrl": "http://b", "addedAt": "yesterday"}""",
        )

        val expected = listOf(
            Favorite(Station("a", "A", "http://a", tags = listOf("jazz", "rock")), now),
            Favorite(Station("b", "B", "http://b"), now),
        )
        assertEquals(FavoritesFileFormat.Decoded(expected, skipped = 0), FavoritesFileFormat.decode(text, now))
    }

    @Test
    fun `foreign files are rejected`() {
        val texts = listOf(
            "",
            "not json",
            "[]",
            "{}",
            """{"format": "other", "version": 1, "stations": []}""",
            """{"format": "waveskein-favorites", "version": 2, "stations": []}""",
        )
        texts.forEach { text ->
            assertThrows(text, WrongFileException::class.java) { FavoritesFileFormat.decode(text, now) }
        }
    }

    private fun file(vararg stations: String) =
        """{"format": "waveskein-favorites", "version": 1, "stations": [${stations.joinToString()}]}"""
}
