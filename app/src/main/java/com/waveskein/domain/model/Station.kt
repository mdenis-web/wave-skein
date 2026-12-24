package com.waveskein.domain.model

/** Unknown text fields are empty, and an unknown bitrate is 0. */
data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String = "",
    val country: String = "",
    val countryCode: String = "",
    val languages: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val codec: String = "",
    val bitrateKbps: Int = 0,
    val isHls: Boolean = false,
    val clickCount: Int = 0,
)
