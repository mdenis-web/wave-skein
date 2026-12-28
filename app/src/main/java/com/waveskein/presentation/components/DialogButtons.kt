package com.waveskein.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Any action beside the main one, which is a [GradientButton]. */
@Composable
fun SecondaryButton(
    @StringRes text: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        // The text of a disabled button stays easy to read, only the border fades.
        border = BorderStroke(1.dp, if (enabled) scheme.outline else scheme.outlineVariant),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) { Text(stringResource(text), color = scheme.onSurfaceVariant, textAlign = TextAlign.Center) }
}

/** The whole lower row of a small dialog, passed to it as the confirm button. */
@Composable
fun DialogButtons(@StringRes confirm: Int, onConfirm: () -> Unit, @StringRes dismiss: Int, onDismiss: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        SecondaryButton(dismiss, onDismiss)
        GradientButton(stringResource(confirm), onConfirm, Modifier.weight(1f))
    }
}
