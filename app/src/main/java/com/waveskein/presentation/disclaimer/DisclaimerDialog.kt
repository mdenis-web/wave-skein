package com.waveskein.presentation.disclaimer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.components.GradientButton
import com.waveskein.presentation.components.ScreenDialog
import com.waveskein.presentation.components.isLowScreen
import com.waveskein.presentation.licenses.LicensesDialog
import com.waveskein.presentation.theme.WaveSkeinTheme

/** Asks for consent. Only the button closes it. */
@Composable
fun DisclaimerDialog(onAccept: () -> Unit, onLinkFailed: () -> Unit) {
    DisclaimerFrame(onDismiss = {}, canDismiss = false, onLinkFailed) { modifier ->
        ConsentButton(onAccept, modifier)
    }
}

/** Shows the accepted text again. */
@Composable
fun DisclaimerReader(onClose: () -> Unit, onLinkFailed: () -> Unit) {
    DisclaimerFrame(onClose, canDismiss = true, onLinkFailed) { modifier ->
        Column(modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GradientButton(stringResource(R.string.close), onClose, Modifier.widthIn(min = 190.dp))
        }
    }
}

@Composable
private fun DisclaimerFrame(
    onDismiss: () -> Unit,
    canDismiss: Boolean,
    onLinkFailed: () -> Unit,
    actions: @Composable (Modifier) -> Unit,
) {
    var isLicenseListOpen by rememberSaveable { mutableStateOf(false) }
    ScreenDialog(onDismiss, canDismiss) {
        val body: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
            ) { DisclaimerText(onOpenLicenses = { isLicenseListOpen = true }, onLinkFailed) }
        }
        val isLow = isLowScreen()
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(if (isLow) 8.dp else 20.dp)
                .widthIn(max = if (isLow) 960.dp else 640.dp)
                .fillMaxSize(),
        ) {
            if (isLow) {
                // On a low screen the button beside the text leaves more lines to read.
                Row {
                    body(Modifier.weight(1f))
                    VerticalDivider()
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(ACTIONS_PART).fillMaxHeight(),
                    ) {
                        Header()
                        actions(Modifier.fillMaxWidth().weight(1f, fill = false))
                    }
                }
            } else {
                BoxWithConstraints {
                    // With large text the lower part must not push out the disclaimer itself.
                    val maxActionsHeight = maxHeight / 2
                    Column {
                        Header()
                        HorizontalDivider()
                        body(Modifier.weight(1f))
                        HorizontalDivider()
                        actions(Modifier.fillMaxWidth().heightIn(max = maxActionsHeight))
                    }
                }
            }
        }
    }
    if (isLicenseListOpen) LicensesDialog(onClose = { isLicenseListOpen = false })
}

private const val ACTIONS_PART = 0.6f

@Composable
private fun Header() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = WaveSkeinTheme.colors.info,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(R.string.disclaimer_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** What the button means is read before the button itself. With large text only the button is always visible. */
@Composable
private fun ConsentButton(onAccept: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.disclaimer_foot),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        )
        GradientButton(stringResource(R.string.disclaimer_accept), onAccept, Modifier.widthIn(min = 190.dp))
    }
}
