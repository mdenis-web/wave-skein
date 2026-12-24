package com.waveskein.domain.model

data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val country: String,
    val codec: String,
    val bitrateKbps: Int,
    val isHls: Boolean,
)
