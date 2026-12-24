package com.waveskein.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.theme.WaveSkeinTheme

private val CardShape = RoundedCornerShape(16.dp)
private val CoverShape = RoundedCornerShape(12.dp)

@Composable
fun StationCard(
    station: Station,
    isCurrent: Boolean,
    isFavorite: Boolean,
    isUnavailable: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val details = listOfNotNull(
        station.country.ifEmpty { null },
        station.codec.ifEmpty { null },
        if (station.bitrateKbps > 0) stringResource(R.string.bitrate, station.bitrateKbps) else null,
        if (station.isHls) "HLS" else null,
    ).joinToString(" · ")
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = scheme.surface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) scheme.primary else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Cover(station.name)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = details,
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isUnavailable) {
                    Text(
                        text = stringResource(R.string.station_unavailable),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.error,
                    )
                }
            }
            FavoriteButton(isFavorite, onFavoriteClick)
        }
    }
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    IconToggleButton(checked = isFavorite, onCheckedChange = { onClick() }) {
        Icon(
            painter = painterResource(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite),
            contentDescription = stringResource(R.string.favorite),
            tint = if (isFavorite) WaveSkeinTheme.colors.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The first letter on a gradient. Station pictures are not loaded yet. */
@Composable
private fun Cover(name: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .background(Brush.linearGradient(WaveSkeinTheme.colors.gradient), CoverShape)
            .clearAndSetSemantics {},
    ) {
        Text(
            text = name.firstOrNull(Char::isLetterOrDigit)?.uppercase().orEmpty(),
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
