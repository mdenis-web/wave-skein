package com.waveskein.domain.repository

/** Saved stations, station pictures and marks of unavailable stations. Favorites and settings are not a part of it. */
interface CacheRepository {
    suspend fun sizeBytes(): Long

    suspend fun clear()
}
