package com.waveskein.data.local

import com.waveskein.domain.repository.SearchHistoryRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class RoomSearchHistoryRepository @Inject constructor(private val dao: SearchHistoryDao, private val clock: Clock) :
    SearchHistoryRepository {
    override val queries: Flow<List<String>> = dao.observe()

    override suspend fun add(query: String) {
        val text = query.trim()
        if (text.isNotEmpty()) dao.add(SearchHistoryEntity(text, clock.millis()), MAX_QUERIES)
    }

    override suspend fun remove(query: String) = dao.delete(query)

    override suspend fun clear() = dao.clear()

    private companion object {
        const val MAX_QUERIES = 10
    }
}
