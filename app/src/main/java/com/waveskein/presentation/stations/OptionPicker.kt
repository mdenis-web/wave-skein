package com.waveskein.presentation.stations

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.StationFilter
import com.waveskein.presentation.components.GradientButton
import com.waveskein.presentation.components.ScreenDialog
import com.waveskein.presentation.components.SecondaryButton
import com.waveskein.presentation.components.isTooLowScreen
import com.waveskein.presentation.components.isWideScreen
import com.waveskein.presentation.theme.WaveSkeinTheme

/** Several values out of a long list. */
@Composable
fun OptionPicker(
    @StringRes title: Int,
    options: List<FilterOption>,
    selected: List<String>,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var pending by rememberSaveable { mutableStateOf(selected) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val text = field.text.trim()
    val found = remember(options, text) { options.filter { it.label.contains(text, ignoreCase = true) } }
    val buttons: @Composable (isFullWidth: Boolean) -> Unit = { isFullWidth ->
        PickerButtons(
            canReset = pending.isNotEmpty(),
            onCancel = onDismiss,
            onReset = { pending = emptyList() },
            onApply = {
                onApply(pending)
                onDismiss()
            },
            isFullWidth = isFullWidth,
        )
    }
    ScreenDialog(onDismiss) {
        val isTooLow = isTooLowScreen()
        // On a phone on its side only one row and a piece of the list fit above the keyboard.
        val isOneRow = isTooLow && isWideScreen()
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                // The space below separates the window from the keyboard.
                .padding(horizontal = 16.dp, vertical = if (isTooLow) 4.dp else 12.dp)
                .widthIn(max = if (isOneRow) 640.dp else 360.dp)
                .heightIn(max = 640.dp),
        ) {
            val space = when {
                isOneRow -> Modifier
                isTooLow -> Modifier.padding(bottom = 8.dp)
                else -> Modifier.padding(top = 18.dp, bottom = 16.dp)
            }
            Column(space) {
                if (!isTooLow) {
                    Text(
                        text = stringResource(title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FindField(field, onChange = { field = it }, Modifier.weight(1f))
                    if (isOneRow) buttons(false)
                }
                OptionList(found, pending, onChange = { pending = it }, Modifier.weight(1f))
                if (!isTooLow) SelectedCount(pending.size)
                if (!isOneRow) buttons(true)
            }
        }
    }
}

@Composable
private fun FindField(value: TextFieldValue, onChange: (TextFieldValue) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.filter_find), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

@Composable
private fun SelectedCount(count: Int) {
    Text(
        text = stringResource(R.string.filter_selected, count, StationFilter.MAX_VALUES_PER_FIELD),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun OptionList(
    options: List<FilterOption>,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxWidth()) {
        items(options, key = { it.value }) { option ->
            val isSelected = option.value in selected
            OptionRow(
                label = option.label,
                isSelected = isSelected,
                isEnabled = isSelected || selected.size < StationFilter.MAX_VALUES_PER_FIELD,
                onToggle = { onChange(if (isSelected) selected - option.value else selected + option.value) },
            )
        }
        if (options.isEmpty()) {
            item { Text(stringResource(R.string.filter_nothing_found), Modifier.padding(20.dp)) }
        }
    }
}

@Composable
private fun PickerButtons(
    canReset: Boolean,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    isFullWidth: Boolean,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = if (isFullWidth) {
            Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        } else {
            Modifier.padding(end = 12.dp)
        },
    ) {
        SecondaryButton(R.string.cancel, onCancel)
        SecondaryButton(R.string.reset, onReset, enabled = canReset)
        GradientButton(stringResource(R.string.apply), onApply, if (isFullWidth) Modifier.weight(1f) else Modifier)
    }
}

@Composable
private fun OptionRow(label: String, isSelected: Boolean, isEnabled: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = WaveSkeinTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(isSelected, isEnabled, Role.Checkbox, onValueChange = { onToggle() })
            .alpha(if (isEnabled) 1f else DISABLED_ALPHA)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .background(if (isSelected) colors.chipActiveBackground else scheme.surfaceVariant, CircleShape)
                .border(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) colors.chipActiveBorder else scheme.onSurfaceVariant,
                    shape = CircleShape,
                ),
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.chipActiveText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(label, fontSize = 15.sp, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal)
    }
}

private const val DISABLED_ALPHA = 0.45f
