package com.waveskein.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {
    @Test
    fun `two letters stand for the station`() {
        val expected = mapOf(
            "Радио Рекорд Technopop" to "РР",
            "101 SMOOTH JAZZ" to "SJ",
            "Европа" to "ЕВ",
            "- Jazz -" to "JA",
            "1.FM" to "FM",
            "101.5" to "15",
            "181" to "18",
            "X" to "X",
            "***" to "",
        )
        assertEquals(expected, expected.mapValues { (name, _) -> name.initials() })
    }
}
