package com.waveskein.presentation.components

import android.animation.ValueAnimator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.stations.stationDetails

private val CardShape = RoundedCornerShape(16.dp)
private val LINE_HEIGHT = 24.sp

/** As many columns as fit. Narrower cards would cut most station names. */
val StationColumns = GridCells.Adaptive(minSize = 320.dp)

/**
 * All cards have the same height: every text takes one line, and a long one moves.
 * Without animations nothing moves, so the texts wrap instead: reading them matters more than equal cards.
 */
@Composable
fun StationCard(
    station: Station,
    isCurrent: Boolean,
    isFavorite: Boolean,
    isUnavailable: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
    // The marquee itself does not follow the "Remove animations" setting.
    isMoving: Boolean = ValueAnimator.areAnimatorsEnabled(),
) {
    val scheme = MaterialTheme.colorScheme
    val current = stringResource(R.string.station_current)
    val maxLines = when {
        isMoving -> 1

        // Large system text needs more lines for the same words.
        LocalDensity.current.fontScale > 1f -> 4

        else -> 2
    }
    // Letters of some scripts, such as Arabic, would make the line taller.
    val lineHeight = with(LocalDensity.current) { LINE_HEIGHT.toDp() }
    val lineModifier = if (isMoving) Modifier.basicMarquee().height(lineHeight) else Modifier
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = scheme.surface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) scheme.primary else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth().semantics {
            role = Role.Button
            if (isCurrent) stateDescription = current
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            StationCover(station.faviconUrl, size = 52.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    fontSize = 15.sp,
                    lineHeight = LINE_HEIGHT,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = lineModifier,
                )
                Text(
                    text = cardDetails(station, isUnavailable),
                    fontSize = 12.sp,
                    lineHeight = LINE_HEIGHT,
                    color = scheme.onSurfaceVariant,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = lineModifier,
                )
            }
            FavoriteButton(isFavorite, onFavoriteClick)
        }
    }
}

/** The mark comes first, so that it is seen before the line moves. */
@Composable
private fun cardDetails(station: Station, isUnavailable: Boolean): AnnotatedString {
    val details = stationDetails(station)
    if (!isUnavailable) return AnnotatedString(details)
    return buildAnnotatedString {
        withStyle(SpanStyle(MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)) {
            append(stringResource(R.string.station_unavailable))
        }
        if (details.isNotEmpty()) append(" · $details")
    }
}
