package com.waveskein.presentation.stations

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.StationSort
import com.waveskein.presentation.components.GradientButton
import com.waveskein.presentation.components.SecondaryButton
import com.waveskein.presentation.theme.WaveSkeinTheme

private val RowShape = RoundedCornerShape(12.dp)

@get:StringRes
val StationSort.title: Int
    get() = when (this) {
        StationSort.POPULAR -> R.string.sort_popular
        StationSort.LEAST_POPULAR -> R.string.sort_least_popular
        StationSort.BEST_QUALITY -> R.string.sort_best_quality
        StationSort.LOWEST_QUALITY -> R.string.sort_lowest_quality
        StationSort.RANDOM -> R.string.sort_random
    }

@get:StringRes
private val StationSort.text: Int
    get() = when (this) {
        StationSort.POPULAR -> R.string.sort_popular_text
        StationSort.LEAST_POPULAR -> R.string.sort_least_popular_text
        StationSort.BEST_QUALITY -> R.string.sort_best_quality_text
        StationSort.LOWEST_QUALITY -> R.string.sort_lowest_quality_text
        StationSort.RANDOM -> R.string.sort_random_text
    }

@get:DrawableRes
private val StationSort.icon: Int
    get() = when (this) {
        StationSort.POPULAR -> R.drawable.ic_trending_down
        StationSort.LEAST_POPULAR -> R.drawable.ic_trending_up
        StationSort.BEST_QUALITY, StationSort.LOWEST_QUALITY -> R.drawable.ic_speed
        StationSort.RANDOM -> R.drawable.ic_shuffle
    }

@Composable
fun SortPanel(current: StationSort, onApply: (StationSort) -> Unit, onDismiss: () -> Unit) {
    var pending by rememberSaveable { mutableStateOf(current) }
    PanelFrame(
        title = R.string.sort,
        onDismiss = onDismiss,
        footer = { close ->
            SecondaryButton(R.string.reset, onClick = { pending = StationSort.POPULAR })
            GradientButton(
                text = stringResource(R.string.apply),
                onClick = {
                    onApply(pending)
                    close()
                },
                modifier = Modifier.weight(1f),
            )
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).selectableGroup().padding(bottom = 8.dp),
        ) {
            StationSort.entries.forEach { sort ->
                SortRow(sort, isSelected = sort == pending, onClick = { pending = sort })
            }
        }
    }
}

@Composable
private fun SortRow(sort: StationSort, isSelected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = WaveSkeinTheme.colors
    val accent = if (isSelected) colors.chipActiveBorder else scheme.onSurfaceVariant
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(if (isSelected) colors.chipActiveBackground else scheme.surfaceVariant)
            .border(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else scheme.outline, RowShape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Box(Modifier.size(20.dp).border(2.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
            if (isSelected) Box(Modifier.size(10.dp).background(accent, CircleShape))
        }
        Icon(painterResource(sort.icon), contentDescription = null, Modifier.size(24.dp), tint = accent)
        Column(Modifier.weight(1f)) {
            Text(stringResource(sort.title), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                text = stringResource(sort.text),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = if (isSelected) colors.chipActiveText else scheme.onSurfaceVariant,
            )
        }
    }
}
