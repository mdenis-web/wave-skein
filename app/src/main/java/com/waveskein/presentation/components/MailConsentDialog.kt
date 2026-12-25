package com.waveskein.presentation.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.waveskein.R

/** A letter contains personal data, so every way to write one starts with this consent. */
@Composable
internal fun MailConsentDialog(onAgree: () -> Unit, onLinkFailed: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val policyUrl = stringResource(R.string.privacy_url)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onAgree()
                },
            ) { Text(stringResource(R.string.consent_agree)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.consent_title), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            LinkedText(
                text = stringResource(R.string.consent_text, CONTACT_EMAIL),
                link = stringResource(R.string.privacy_title),
                onClick = { if (!context.openPage(policyUrl)) onLinkFailed() },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
    )
}
