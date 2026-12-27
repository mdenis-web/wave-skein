package com.waveskein.domain.model

import java.net.URI
import java.net.URISyntaxException

/** The icon of the station's own website, for stations without a picture in the directory. */
object SiteIcon {
    /** Large enough for a card. Smaller icons look worse than letters. */
    const val MIN_SIZE_PX = 48

    private const val LARGE = "/apple-touch-icon.png"
    private const val SMALL = "/favicon.ico"

    /** Many stations give a page on these sites, and the icon there belongs to the site and not to the station. */
    private val SHARED_SITES = setOf(
        "facebook.com",
        "instagram.com",
        "pcradio.ru",
        "streamtheworld.com",
        "t.me",
        "top-radio.ru",
        "twitter.com",
        "uber.radio",
        "vk.com",
        "x.com",
        "youtube.com",
        "zeno.fm",
    )

    /** Empty when [homepage] is not the address of the station's own website. */
    fun of(homepage: String): String {
        val address = try {
            URI(homepage.trim())
        } catch (_: URISyntaxException) {
            null
        }
        val scheme = address?.scheme?.lowercase()
        val host = address?.host?.lowercase()
        val isOwnSite = host != null && SHARED_SITES.none { host == it || host.endsWith(".$it") }
        if (!isOwnSite || scheme !in setOf("http", "https")) return ""
        val port = if (address.port == -1) "" else ":${address.port}"
        return "$scheme://$host$port$LARGE"
    }

    /** What to try when [url] does not work. */
    fun fallbackFor(url: String): String? = if (url.endsWith(LARGE)) url.removeSuffix(LARGE) + SMALL else null

    fun isSmall(url: String): Boolean = url.endsWith(SMALL)
}
