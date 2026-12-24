package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.presentation.theme.WaveSkeinTheme

/** The track, or what the player is doing. */
@Composable
internal fun PlayerStatus(playback: PlaybackState, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val text = when (playback.status) {
        Status.BUFFERING -> stringResource(R.string.status_buffering)
        Status.FAILED -> stringResource(R.string.status_failed)
        Status.PLAYING -> playback.trackTitle ?: stringResource(R.string.status_playing)
        Status.PAUSED, Status.IDLE -> stringResource(R.string.status_paused)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (playback.status == Status.PLAYING) LiveLabel()
        Text(
            text = text,
            color = if (playback.status == Status.FAILED) scheme.error else scheme.onSurfaceVariant,
            fontSize = fontSize,
            maxLines = 1,
            modifier = Modifier.basicMarquee(),
        )
    }
}

@Composable
private fun LiveLabel() {
    val color = WaveSkeinTheme.colors.favorite
    Text(
        text = stringResource(R.string.live),
        color = color,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.border(1.dp, color, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp),
    )
}

@Composable
internal fun PlayButton(status: Status, onClick: () -> Unit, size: Dp) {
    val isActive = status == Status.PLAYING || status == Status.BUFFERING
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(WaveSkeinTheme.colors.gradient))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        val color = MaterialTheme.colorScheme.onPrimary
        if (status == Status.BUFFERING) {
            CircularProgressIndicator(Modifier.size(size - 6.dp).clearAndSetSemantics {}, color, strokeWidth = 2.dp)
        }
        Icon(
            painter = painterResource(if (isActive) R.drawable.ic_pause else R.drawable.ic_play),
            contentDescription = stringResource(if (isActive) R.string.pause else R.string.play),
            tint = color,
            modifier = Modifier.size(size * PLAY_ICON_PART),
        )
    }
}

@Composable
internal fun StopButton(onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_stop),
            contentDescription = stringResource(R.string.stop),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val PLAY_ICON_PART = 0.58f
