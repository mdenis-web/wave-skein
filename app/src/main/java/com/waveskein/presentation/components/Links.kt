package com.waveskein.presentation.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.core.net.toUri
import com.waveskein.R
import timber.log.Timber

const val CONTACT_EMAIL = "waveskein@gmail.com"
const val SOURCE_CODE_URL = "https://github.com/mdenis-web/wave-skein"

/** Returns false when the device has no suitable app. */
fun Context.openPage(url: String): Boolean = open(Intent(Intent.ACTION_VIEW, url.toUri()))

/**
 * Opens a draft that the user sends. Returns false when the device has no mail app.
 * Call it only after [MailConsentDialog], because the letter says that the consent is given.
 */
fun Context.writeEmail(subject: String = "", body: String = getString(R.string.consent_mark)): Boolean {
    val fields = listOf("subject" to subject, "body" to body)
        .filter { (_, value) -> value.isNotEmpty() }
        .joinToString("&") { (name, value) -> "$name=${Uri.encode(value)}" }
    return open(Intent(Intent.ACTION_SENDTO, "mailto:$CONTACT_EMAIL?$fields".toUri()))
}

private fun Context.open(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    Timber.w(e, "No app for %s", intent.action)
    false
}

/** Text in which the part equal to [link] can be tapped. */
@Composable
fun LinkedText(
    text: String,
    link: String,
    onClick: () -> Unit,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val linkStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    val content = buildAnnotatedString {
        append(text.substringBefore(link))
        withLink(LinkAnnotation.Clickable(link, TextLinkStyles(linkStyle)) { onClick() }) { append(link) }
        append(text.substringAfter(link))
    }
    Text(content, style = style, color = color, modifier = modifier)
}
