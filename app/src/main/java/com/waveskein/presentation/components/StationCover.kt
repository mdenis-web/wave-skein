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
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.waveskein.presentation.theme.WaveSkeinTheme

/** How much of the picture the first letter takes. */
private const val LETTER_PART = 0.38f
private const val CORNER_PART = 0.25f

/** The station picture. The first letter of the name is shown until it loads or when there is none. */
@Composable
fun StationCover(name: String, pictureUrl: String, size: Dp, modifier: Modifier = Modifier) {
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
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape((size * CORNER_PART).coerceAtMost(24.dp)))
            .then(background)
            .clearAndSetSemantics {},
    ) {
        if (!isLoaded) {
            Text(
                text = name.firstOrNull(Char::isLetterOrDigit)?.uppercase().orEmpty(),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = with(LocalDensity.current) { (size * LETTER_PART).toSp() },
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
