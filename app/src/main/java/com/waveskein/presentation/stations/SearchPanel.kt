package com.waveskein.presentation.stations

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.presentation.components.GradientButton
import com.waveskein.presentation.components.SecondaryButton
import com.waveskein.presentation.components.withCaretAtEnd

@Composable
fun SearchPanel(
    current: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(current.withCaretAtEnd()) }
    val text = field.text
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(text) { viewModel.onTextChange(text) }

    // An empty text is allowed only to cancel the applied search.
    val canApply = text.isNotBlank() || current.isNotEmpty()
    fun apply(name: String, close: () -> Unit) {
        viewModel.onSearch(name)
        onApply(name)
        close()
    }
    PanelFrame(
        title = R.string.search_title,
        onDismiss = onDismiss,
        hasTextField = true,
        footer = { close ->
            SecondaryButton(
                text = R.string.clear,
                enabled = text.isNotEmpty(),
                onClick = {
                    field = TextFieldValue()
                    focus.requestFocus()
                },
            )
            GradientButton(
                text = stringResource(R.string.search_action),
                icon = R.drawable.ic_search,
                enabled = canApply,
                onClick = { apply(text, close) },
                modifier = Modifier.weight(1f),
            )
        },
    ) { close ->
        OutlinedTextField(
            value = field,
            onValueChange = { field = it },
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (canApply) apply(text, close) }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        if (text.isBlank()) {
            RecentQueries(
                queries = recent,
                onClick = { apply(it, close) },
                onRemove = viewModel::onRemove,
                onClear = viewModel::onClearHistory,
            )
        } else {
            Suggestions(text, suggestions, onClick = { field = it.withCaretAtEnd() })
        }
    }
}

@Composable
private fun Suggestions(text: String, names: List<String>, onClick: (String) -> Unit) {
    if (names.isEmpty()) {
        val isShort = text.trim().length < SearchViewModel.MIN_LENGTH
        Text(
            text = stringResource(if (isShort) R.string.search_type_more else R.string.search_no_suggestions),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        return
    }
    LazyColumn { items(names) { NameRow(R.drawable.ic_search, it, onClick) } }
}

@Composable
private fun RecentQueries(
    queries: List<String>,
    onClick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (queries.isEmpty()) return
    LazyColumn {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = stringResource(R.string.search_recent),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                // The panel has one more "Clear" button.
                val label = stringResource(R.string.settings_clear_history)
                TextButton(onClear) {
                    Text(stringResource(R.string.clear), Modifier.semantics { contentDescription = label })
                }
            }
        }
        items(queries, key = { it }) { query ->
            NameRow(R.drawable.ic_history, query, onClick) {
                IconButton(onClick = { onRemove(query) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.search_remove, query),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NameRow(
    @DrawableRes icon: Int,
    name: String,
    onClick: (String) -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick(name) }
            .heightIn(min = 48.dp)
            .padding(start = 10.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(name, Modifier.weight(1f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}
