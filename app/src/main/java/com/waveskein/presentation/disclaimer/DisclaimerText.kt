package com.waveskein.presentation.disclaimer

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.components.CONTACT_EMAIL
import com.waveskein.presentation.components.LinkedText
import com.waveskein.presentation.components.MailConsentDialog
import com.waveskein.presentation.components.openPage
import com.waveskein.presentation.components.writeEmail

private val BodyStyle = TextStyle(fontSize = 13.sp, lineHeight = 20.sp)

/** Documents on the project site, in the language of the app. */
enum class LegalDocument(@param:StringRes val title: Int, @param:StringRes val url: Int) {
    TERMS(R.string.terms_title, R.string.terms_url),
    PRIVACY(R.string.privacy_title, R.string.privacy_url),
    COPYRIGHT(R.string.copyright_title, R.string.copyright_url),
}

@Composable
internal fun DisclaimerText(onOpenLicenses: () -> Unit, onLinkFailed: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var isConsentOpen by rememberSaveable { mutableStateOf(false) }
    Text(stringResource(R.string.disclaimer_intro), style = BodyStyle, color = scheme.onSurface)
    Text(
        text = stringResource(R.string.disclaimer_age),
        style = BodyStyle.copy(fontWeight = FontWeight.Bold),
        color = scheme.onSurface,
    )
    Section(R.string.disclaimer_section_service, R.string.disclaimer_service_body)
    Section(R.string.disclaimer_section_third_party, R.string.disclaimer_third_party_body)
    Section(R.string.disclaimer_section_directory, R.string.disclaimer_directory_body)
    SectionTitle(R.string.disclaimer_section_removal)
    LinkedText(
        text = stringResource(R.string.disclaimer_removal_body, CONTACT_EMAIL),
        link = CONTACT_EMAIL,
        onClick = { isConsentOpen = true },
        style = BodyStyle,
        color = scheme.onSurfaceVariant,
    )
    Section(R.string.disclaimer_section_liability, R.string.disclaimer_liability_body)
    Section(R.string.disclaimer_section_user, R.string.disclaimer_user_body)
    Section(R.string.disclaimer_section_data, R.string.disclaimer_data_body)
    Section(R.string.disclaimer_section_licenses, R.string.disclaimer_licenses_body)
    LegalDocument.entries.forEach { document ->
        val url = stringResource(document.url)
        LinkRow(document.title) { if (!context.openPage(url)) onLinkFailed() }
    }
    LinkRow(R.string.licenses_title, onOpenLicenses)
    if (isConsentOpen) {
        MailConsentDialog(
            onAgree = { if (!context.writeEmail()) onLinkFailed() },
            onLinkFailed = onLinkFailed,
            onDismiss = { isConsentOpen = false },
        )
    }
}

@Composable
private fun Section(@StringRes title: Int, @StringRes text: Int) {
    SectionTitle(title)
    Text(stringResource(text), style = BodyStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = BodyStyle.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun LinkRow(@StringRes title: Int, onClick: () -> Unit) {
    Text(
        text = stringResource(title),
        style = BodyStyle.copy(textDecoration = TextDecoration.Underline),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
    )
}
