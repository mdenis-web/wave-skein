package com.waveskein.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import com.waveskein.R
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.launch

private const val HEART_MS = 380
private const val HEART_SCALE = 1.35f

@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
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
