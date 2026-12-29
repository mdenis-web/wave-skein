package com.waveskein.presentation.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.components.DialogButtons
import com.waveskein.presentation.components.SecondaryButton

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

@Composable
private fun DialogTitle(@StringRes title: Int) {
    Text(stringResource(title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
}
