package com.waveskein.domain.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenStationsTest {
    private fun station(id: String, vararg tags: String) =
        Station(id, "Station $id", "http://$id", faviconUrl = "http://logo", tags = tags.toList())

    @Test
    fun `stations with tags for adults are hidden, but only by a whole tag`() {
        val stations = listOf(
            station("a", "jazz", "erotic"),
            station("b", "NSFW"),
            station("c", "adult contemporary", "adult"),
            station("d", "sex pistols", "xxxtentacion"),
        )

        assertEquals(listOf("c", "d"), HiddenStations().applyTo(stations).map { it.id })
    }

    @Test
    fun `listed stations and logos are hidden`() {
        val hidden = HiddenStations(stationIds = setOf("a"), logoIds = setOf("b"))

        assertEquals(
            listOf(station("b").copy(faviconUrl = ""), station("c")),
            hidden.applyTo(listOf(station("a"), station("b"), station("c"))),
        )
    }

    /** The published copy of the directory is made by a script and must leave out the same stations. */
    @Test
    fun `script of the directory copy has the same tags`() {
        val line = File("../scripts/build-catalog-copy.py").readLines().single { it.startsWith("ADULT_TAGS = ") }

        assertEquals(ADULT_TAGS, Regex("""\w+(?=")""").findAll(line).map { it.value }.toSet())
    }
}
