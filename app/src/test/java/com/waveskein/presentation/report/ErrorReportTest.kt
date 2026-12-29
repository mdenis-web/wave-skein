package com.waveskein.presentation.report

import com.waveskein.domain.repository.CrashRecord
import com.waveskein.domain.repository.ErrorRecord
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorReportTest {
    @Test
    fun `each error takes one line`() {
        val time = Instant.parse("2026-12-24T09:08:07Z")
        val errors = listOf(ErrorRecord(time, "STATION_UNAVAILABLE", "a"), ErrorRecord(time, "NO_CONNECTION"))

        assertEquals(
            "2026-12-24 09:08:07 UTC STATION_UNAVAILABLE a\n2026-12-24 09:08:07 UTC NO_CONNECTION",
            errors.toReportLines(),
        )
    }

    @Test
    fun `a crash has its version and place`() {
        val time = Instant.parse("2026-12-24T09:08:07Z")
        val crashes = listOf(
            CrashRecord(time, "1.0 (7)", "ANR", "    at a.b"),
            CrashRecord(time, "1.0 (7)", "NATIVE_CRASH", ""),
        )

        assertEquals(
            listOf(
                "2026-12-24 09:08:07 UTC 1.0 (7) ANR",
                "    at a.b",
                "",
                "2026-12-24 09:08:07 UTC 1.0 (7) NATIVE_CRASH",
            ),
            crashes.toReportText().lines(),
        )
    }
}
