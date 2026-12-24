package com.waveskein.domain.repository

import kotlinx.coroutines.flow.Flow

interface SearchHistoryRepository {
    /** The last used query comes first. */
    val queries: Flow<List<String>>

    /** A repeated query moves to the top. Blank queries are ignored. */
    suspend fun add(query: String)

    suspend fun remove(query: String)

    suspend fun clear()
}
