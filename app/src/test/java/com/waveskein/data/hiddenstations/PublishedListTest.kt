package com.waveskein.data.hiddenstations

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

private val Uuid = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")

/** A mistake in this file would reach every installed copy of the app. */
class PublishedListTest {
    @Test
    fun `published list is correct`() {
        val list = Json.decodeFromString<HiddenStationsDto>(File("../docs/blocked-stations.json").readText())

        list.stations.forEach { entry ->
            assertTrue("Wrong id: ${entry.id}", Uuid.matches(entry.id))
            assertTrue("Wrong value: ${entry.hide}", entry.hide in setOf("station", "logo"))
        }
    }
}
