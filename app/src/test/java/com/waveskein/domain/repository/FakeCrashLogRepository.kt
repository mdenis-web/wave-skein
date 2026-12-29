package com.waveskein.domain.repository

class FakeCrashLogRepository(private var records: List<CrashRecord>) : CrashLogRepository {
    private var isNew = records.isNotEmpty()

    override suspend fun getAll() = records

    override suspend fun takeNew() = isNew.also { isNew = false }

    override suspend fun clear() {
        records = emptyList()
    }
}
