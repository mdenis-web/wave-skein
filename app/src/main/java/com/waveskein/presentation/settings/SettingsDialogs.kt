package com.waveskein.presentation.settings

import android.content.ClipData
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.components.CONTACT_EMAIL
import com.waveskein.presentation.components.DialogButtons
import com.waveskein.presentation.components.SecondaryButton
import kotlinx.coroutines.launch

/** A choice is applied at once and closes the dialog. */
@Composable
internal fun <T> ChoiceDialog(
    @StringRes title: Int,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { SecondaryButton(R.string.cancel, onDismiss) },
        title = { DialogTitle(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(value == selected, role = Role.RadioButton) {
                                onSelect(value)
                                onDismiss()
                            }.heightIn(min = 48.dp),
                    ) {
                        RadioButton(value == selected, onClick = null)
                        Text(label, fontSize = 15.sp)
                    }
                }
            }
        },
    )
}

@Composable
internal fun ClearCacheDialog(isOnline: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButtons(
                confirm = R.string.clear,
                onConfirm = {
                    onConfirm()
                    onDismiss()
                },
                dismiss = R.string.cancel,
                onDismiss = onDismiss,
            )
        },
        title = { DialogTitle(R.string.settings_clear_cache_question) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(stringResource(R.string.settings_clear_cache_text))
                if (!isOnline) {
                    Text(stringResource(R.string.settings_clear_cache_offline), fontWeight = FontWeight.Bold)
                }
            }
        },
    )
}

/** For a device without a mail app: the text can be sent in any other way. */
@Composable
internal fun ReportTextDialog(report: String, onCopied: () -> Unit, onDismiss: () -> Unit) {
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
