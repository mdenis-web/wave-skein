package com.waveskein.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.waveskein.domain.model.SiteIcon
import com.waveskein.presentation.theme.WaveSkeinTheme
import java.io.IOException
import java.util.Collections

/** How much of the picture the height of the letters takes. */
private const val LETTER_PART = 0.36f
private const val LETTER_COUNT = 2
private const val CORNER_PART = 0.25f

/** Addresses without a picture, so that scrolling does not ask for them again. Forgotten with the process. */
private val brokenUrls = Collections.synchronizedSet(mutableSetOf<String>())

/** The station picture. Two letters of the name are shown until it loads or when there is none. */
@Composable
fun StationCover(name: String, pictureUrl: String, size: Dp, modifier: Modifier = Modifier) {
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
            Text(
                text = name.initials(),
                maxLines = 1,
                softWrap = false,
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = with(LocalDensity.current) { (size * LETTER_PART).toSp() },
                fontWeight = FontWeight.ExtraBold,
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

/** First letters of two words, or two letters of a single word. Numbers are used only when there are no letters. */
internal fun String.initials(): String {
    val words = split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotEmpty)
    val chosen = words.filter { it.first().isLetter() }.ifEmpty { words }
    val letters = if (chosen.size > 1) chosen.map { it.first() } else chosen.firstOrNull().orEmpty().toList()
    return letters.take(LETTER_COUNT).joinToString("").uppercase()
}
