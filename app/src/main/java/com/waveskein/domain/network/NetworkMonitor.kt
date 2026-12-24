package com.waveskein.domain.network

fun interface NetworkMonitor {
    /** True when the device has a network with working internet access. */
    fun isOnline(): Boolean
}
