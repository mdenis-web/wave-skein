package com.waveskein.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SiteIconTest {
    @Test
    fun `icon is taken from the root of the website`() {
        assertEquals("https://jazz.example/apple-touch-icon.png", SiteIcon.of(" https://Jazz.example/live?x=1 "))
        assertEquals("http://jazz.example:8000/apple-touch-icon.png", SiteIcon.of("http://jazz.example:8000"))
    }

    @Test
    fun `wrong addresses and shared sites have no icon`() {
        listOf("", "null", "jazz.example", "ftp://jazz.example", "http://a b", "https://m.facebook.com/jazz")
            .forEach { assertEquals(it, "", SiteIcon.of(it)) }
    }

    @Test
    fun `small icon is tried after the large one`() {
        assertEquals("https://a/favicon.ico", SiteIcon.fallbackFor("https://a/apple-touch-icon.png"))
        assertEquals(null, SiteIcon.fallbackFor("https://a/favicon.ico"))
        assertEquals(null, SiteIcon.fallbackFor("https://a/logo.png"))
    }
}
