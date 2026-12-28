package com.waveskein.domain.repository

import java.time.Instant

class FakeErrorLogRepository : ErrorLogRepository {
    var records = emptyList<ErrorRecord>()

    override suspend fun getAll() = records

    override suspend fun add(type: String, stationId: String?) {
        records = listOf(ErrorRecord(Instant.EPOCH, type, stationId)) + records
    }

    override suspend fun clear() {
        records = emptyList()
    }
}
