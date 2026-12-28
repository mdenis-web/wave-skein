package com.waveskein.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.waveskein.R
import com.waveskein.domain.model.SiteIcon
import com.waveskein.presentation.theme.WaveSkeinTheme
import java.io.IOException
import java.util.Collections

private const val ICON_PART = 0.62f
private const val CORNER_PART = 0.25f

/** How much of the large cover the station picture takes. The rest is for the waves. */
private const val PICTURE_PART = 0.6f

/** Addresses without a picture, so that scrolling does not ask for them again. Forgotten with the process. */
private val brokenUrls = Collections.synchronizedSet(mutableSetOf<String>())

/** The station picture over waves, which move while the station [isPlaying]. */
@Composable
fun PlayingCover(pictureUrl: String, isPlaying: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(WaveSkeinTheme.colors.splashBackground))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        SoundWaves(isPlaying, Modifier.matchParentSize())
        StationCover(pictureUrl, size * PICTURE_PART)
    }
}

/** The station picture. The same icon for all stations is shown until it loads or when there is none. */
@Composable
fun StationCover(pictureUrl: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var url by remember(pictureUrl) { mutableStateOf(pictureUrl.skipBroken()) }
    val request = remember(url) { ImageRequest.Builder(context).data(url).crossfade(true).build() }
    var isLoaded by remember(url) { mutableStateOf(false) }
    // Many pictures are transparent, so a loaded one gets a plain background.
    val background = if (isLoaded) {
        Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    } else {
        Modifier.background(Brush.linearGradient(WaveSkeinTheme.colors.gradient))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape((size * CORNER_PART).coerceAtMost(24.dp)))
            .then(background)
            .clearAndSetSemantics {},
    ) {
        if (!isLoaded) {
            Icon(
                painter = painterResource(R.drawable.ic_station),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(size * ICON_PART),
            )
        }
        url?.let { address ->
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = {
                    if (it.isTooSmall(address)) {
                        brokenUrls += address
                        url = null
                    } else {
                        isLoaded = true
                    }
                },
                onError = {
                    // Without a network the picture may still be there.
                    if (it.result.throwable !is IOException) brokenUrls += address
                    url = SiteIcon.fallbackFor(address)?.skipBroken()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun String.skipBroken(): String? = when {
    isEmpty() -> null
    this !in brokenUrls -> this
    else -> SiteIcon.fallbackFor(this)?.takeIf { it !in brokenUrls }
}

private fun AsyncImagePainter.State.Success.isTooSmall(url: String) =
    SiteIcon.isSmall(url) && result.image.width < SiteIcon.MIN_SIZE_PX
