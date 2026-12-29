package com.waveskein.data.crashlog

import com.waveskein.domain.repository.CrashLogRepository
import com.waveskein.domain.repository.CrashRecord
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class DeviceCrashLogRepository @Inject constructor(private val file: CrashFile, private val exits: ProcessExits) :
    CrashLogRepository {
    override suspend fun getAll(): List<CrashRecord> = withContext(Dispatchers.IO) {
        file.read().crashes.map { it.toRecord() }
    }

    override suspend fun takeNew(): Boolean = withContext(Dispatchers.IO) {
        var hasNew = false
        update { content ->
            val found = exits.after(content.exitsReadAtMs)
            val all = content + found
            hasNew = all.crashes.any { !it.isShown }
            all.copy(
                crashes = all.crashes.map { it.copy(isShown = true) },
                exitsReadAtMs = found.maxOfOrNull { it.time.toEpochMilli() } ?: content.exitsReadAtMs,
            )
        }
        hasNew
    }

    /** The time of the last exit stays, otherwise the system would give the same exits again. */
    override suspend fun clear() = withContext(Dispatchers.IO) { update { it.copy(crashes = emptyList()) } }

    private fun update(change: (CrashFile.Content) -> CrashFile.Content) {
        try {
            file.update(change)
        } catch (e: IOException) {
            Timber.w(e, "Could not save the crash log")
        }
    }
}
