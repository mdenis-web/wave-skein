package com.waveskein.presentation.report

import android.content.Context
import android.os.Build
import com.waveskein.BuildConfig
import com.waveskein.R
import com.waveskein.domain.repository.CrashRecord
import com.waveskein.domain.repository.ErrorRecord
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val TimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)

/** The text of the letter. It has nothing that tells who the user is, what they searched for or saved. */
fun Context.errorReport(errors: List<ErrorRecord>, crashes: List<CrashRecord>): String = getString(
    R.string.report_body,
    "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    "${Build.MANUFACTURER} ${Build.MODEL}",
    "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    errors.toReportLines().ifEmpty { getString(R.string.report_no_errors) },
    crashes.toReportText().ifEmpty { getString(R.string.report_no_errors) },
) + getString(R.string.consent_mark)

internal fun List<ErrorRecord>.toReportLines(): String = joinToString("\n") { error ->
    listOfNotNull(TimeFormat.format(error.time), error.type, error.stationId).joinToString(" ")
}

internal fun List<CrashRecord>.toReportText(): String = joinToString("\n\n") { crash ->
    listOf("${TimeFormat.format(crash.time)} ${crash.appVersion} ${crash.type}", crash.place)
        .filter(String::isNotEmpty)
        .joinToString("\n")
}
