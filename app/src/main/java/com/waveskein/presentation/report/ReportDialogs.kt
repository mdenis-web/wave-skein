package com.waveskein.presentation.report

import android.content.ClipData
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.presentation.components.CONTACT_EMAIL
import com.waveskein.presentation.components.DialogButtons
import com.waveskein.presentation.components.MailConsentDialog
import com.waveskein.presentation.components.writeEmail
import kotlinx.coroutines.launch

/** After a crash the next start asks once whether to send a report. */
@Composable
fun CrashOffer(viewModel: ReportViewModel = hiltViewModel()) {
    val isOffered by viewModel.isOffered.collectAsStateWithLifecycle()
    var isSending by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.checkCrashes() }
    if (isSending) {
        SendReport(viewModel, onClose = { isSending = false })
    } else if (isOffered) {
        CrashDialog(
            onSend = {
                isSending = true
                viewModel.onOfferClose()
            },
            onDismiss = viewModel::onOfferClose,
        )
    }
}

@Composable
internal fun CrashDialog(onSend: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButtons(R.string.crash_send, onSend, R.string.crash_later, onDismiss) },
        title = { DialogTitle(R.string.crash_title) },
        text = { Text(stringResource(R.string.crash_text), Modifier.verticalScroll(rememberScrollState())) },
    )
}

/** Asks for the consent and opens a letter with the last errors, or shows its text when there is no mail app. */
@Composable
internal fun SendReport(viewModel: ReportViewModel, onClose: () -> Unit) {
    var isAgreed by rememberSaveable { mutableStateOf(false) }
    var unsentReport by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val subject = stringResource(R.string.report_subject)
    if (!isAgreed) {
        MailConsentDialog(
            onAgree = { isAgreed = true },
            onLinkFailed = viewModel::onLinkFailed,
            onDismiss = { if (!isAgreed) onClose() },
        )
        return
    }
    LaunchedEffect(Unit) {
        if (unsentReport != null) return@LaunchedEffect
        val report = context.errorReport(viewModel.lastErrors(), viewModel.lastCrashes())
        if (context.writeEmail(subject, report)) {
            viewModel.onReportTaken()
            onClose()
        } else {
            unsentReport = report
        }
    }
    unsentReport?.let { ReportTextDialog(it, viewModel::onReportTaken, onDismiss = onClose) }
}

/** For a device without a mail app: the text can be sent in any other way. */
@Composable
private fun ReportTextDialog(report: String, onCopied: () -> Unit, onDismiss: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.settings_report)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButtons(
                confirm = R.string.copy,
                onConfirm = {
                    scope.launch {
                        val text = "$CONTACT_EMAIL\n\n$report"
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
                        onCopied()
                        onDismiss()
                    }
                },
                dismiss = R.string.close,
                onDismiss = onDismiss,
            )
        },
        title = { DialogTitle(R.string.report_no_mail_title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(R.string.report_no_mail_text, CONTACT_EMAIL))
                SelectionContainer { Text(report, fontSize = 12.sp, lineHeight = 17.sp) }
            }
        },
    )
}

@Composable
private fun DialogTitle(@StringRes title: Int) {
    Text(stringResource(title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
}
