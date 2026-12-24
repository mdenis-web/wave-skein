package com.waveskein.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.presentation.stations.stationDetails
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(16.dp)
private val CoverShape = RoundedCornerShape(12.dp)
private const val HEART_MS = 380
private const val HEART_SCALE = 1.35f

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
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = scheme.surface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) scheme.primary else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth().semantics { selected = isCurrent },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Cover(station.name, station.faviconUrl)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    text = stationDetails(station),
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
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
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    IconToggleButton(
        checked = isFavorite,
        onCheckedChange = {
            onClick()
            scope.launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = HEART_MS
                        HEART_SCALE at HEART_MS / 2
                    },
                )
            }
        },
    ) {
        Icon(
            painter = painterResource(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite),
            contentDescription = stringResource(R.string.favorite),
            tint = if (isFavorite) WaveSkeinTheme.colors.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        )
    }
}

/** The station picture. The first letter of the name is shown until it loads or when there is none. */
@Composable
private fun Cover(name: String, pictureUrl: String) {
    val context = LocalContext.current
    val request = remember(pictureUrl) { ImageRequest.Builder(context).data(pictureUrl).crossfade(true).build() }
    var isLoaded by remember(pictureUrl) { mutableStateOf(false) }
    // Many pictures are transparent, so a loaded one gets a plain background.
    val background = if (isLoaded) {
        Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    } else {
        Modifier.background(Brush.linearGradient(WaveSkeinTheme.colors.gradient))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .clip(CoverShape)
            .then(background)
            .clearAndSetSemantics {},
    ) {
        if (!isLoaded) {
            Text(
                text = name.firstOrNull(Char::isLetterOrDigit)?.uppercase().orEmpty(),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        if (pictureUrl.isNotEmpty()) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { isLoaded = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
