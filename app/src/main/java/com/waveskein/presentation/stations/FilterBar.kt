package com.waveskein.presentation.stations

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.waveskein.R
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort

private val ButtonShape = RoundedCornerShape(10.dp)

@Composable
fun FilterBar(query: StationQuery, onOpen: (StationPanel) -> Unit, modifier: Modifier = Modifier) {
    val applied = stringResource(R.string.badge_active)
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            BarButton(
                icon = R.drawable.ic_search,
                label = R.string.search,
                badge = if (query.name.isEmpty()) null else BADGE_CHECK,
                state = query.name.ifEmpty { null },
                onClick = { onOpen(StationPanel.SEARCH) },
            )
            BarButton(
                icon = R.drawable.ic_filter,
                label = R.string.filter,
                badge = if (query.filter.count == 0) null else query.filter.count.toString(),
                state = if (query.filter.count == 0) null else applied,
                onClick = { onOpen(StationPanel.FILTER) },
            )
            BarButton(
                icon = R.drawable.ic_sort,
                label = R.string.sort,
                badge = if (query.sort == StationSort.POPULAR) null else BADGE_CHECK,
                state = stringResource(query.sort.title),
                onClick = { onOpen(StationPanel.SORT) },
            )
        }
        HorizontalDivider()
    }
}

/** [badge] is only seen, and [state] is only spoken. */
@Composable
private fun BarButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    badge: String?,
    state: String?,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // IconButton cuts its content to a circle, and the badge is in the corner.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (state != null) stateDescription = state },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(if (badge == null) Color.Transparent else scheme.primary.copy(alpha = 0.1f), ButtonShape),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = stringResource(label),
                tint = if (badge == null) scheme.onSurface else scheme.primary,
                modifier = Modifier.size(22.dp),
            )
            if (badge != null) Badge(badge, Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    // The badge does not grow with the font, or it would cover the icon. The state is spoken by the button.
    val density = LocalDensity.current
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onPrimary,
        fontSize = with(density) { 9.dp.toSp() },
        lineHeight = with(density) { 14.dp.toSp() },
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clearAndSetSemantics {}
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .sizeIn(minWidth = 14.dp, minHeight = 14.dp)
            .padding(horizontal = 3.dp),
    )
}

private const val BADGE_CHECK = "✓"
