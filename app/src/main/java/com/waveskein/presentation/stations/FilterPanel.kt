package com.waveskein.presentation.stations

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.StationFilter
import com.waveskein.presentation.components.GradientButton
import com.waveskein.presentation.components.SecondaryButton

private val FieldShape = RoundedCornerShape(14.dp)
private const val VALUES_IN_SUMMARY = 2

@Composable
fun FilterPanel(current: StationFilter, onApply: (StationFilter) -> Unit, onDismiss: () -> Unit) {
    var languages by rememberSaveable { mutableStateOf(current.languages.toList()) }
    var countries by rememberSaveable { mutableStateOf(current.countryCodes.toList()) }
    var genres by rememberSaveable { mutableStateOf(current.genres.toList()) }
    PanelFrame(
        title = R.string.filter,
        onDismiss = onDismiss,
        footer = { close ->
            SecondaryButton(
                text = R.string.reset,
                onClick = {
                    languages = emptyList()
                    countries = emptyList()
                    genres = emptyList()
                },
            )
            GradientButton(
                text = stringResource(R.string.apply),
                onClick = {
                    onApply(StationFilter(languages.toSet(), countries.toSet(), genres.toSet()))
                    close()
                },
                modifier = Modifier.weight(1f),
            )
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        ) {
            LanguageField(languages, onChange = { languages = it })
            FilterField(
                title = R.string.filter_country,
                emptyText = R.string.filter_country_any,
                options = countryOptions(),
                selected = countries,
                onChange = { countries = it },
            )
            FilterField(
                title = R.string.filter_genre,
                emptyText = R.string.filter_genre_any,
                options = genreOptions(),
                selected = genres,
                onChange = { genres = it },
            )
        }
    }
}

@Composable
private fun LanguageField(selected: List<String>, onChange: (List<String>) -> Unit) {
    FilterField(
        title = R.string.filter_language,
        emptyText = R.string.filter_language_any,
        options = languageOptions(),
        selected = selected,
        onChange = onChange,
    )
    if (selected.isNotEmpty()) {
        Text(
            text = stringResource(R.string.filter_language_note),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FilterField(
    @StringRes title: Int,
    @StringRes emptyText: Int,
    options: List<FilterOption>,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val labels = options.filter { it.value in selected }.map { it.label }
    val hiddenCount = labels.size - VALUES_IN_SUMMARY
    val summary = labels.take(VALUES_IN_SUMMARY).joinToString() + if (hiddenCount > 0) " +$hiddenCount" else ""
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(role = Role.DropdownList) { isOpen = true },
    ) {
        Text(stringResource(title), color = scheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surfaceVariant, FieldShape)
                .border(1.dp, scheme.outline, FieldShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = summary.ifEmpty { stringResource(emptyText) },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, tint = scheme.onSurfaceVariant)
        }
    }
    if (isOpen) {
        OptionPicker(title, options, selected, onApply = onChange, onDismiss = { isOpen = false })
    }
}
