package com.waveskein.presentation.main

import android.animation.ValueAnimator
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.presentation.theme.WaveSkeinTheme

/**
 * The track, or what the player is doing. One line moves when it is too long, and the full player shows all the text.
 * [isSpoken] tells TalkBack to read changes. New tracks are not read, because they would interrupt the music.
 */
@Composable
internal fun PlayerStatus(
    playback: PlaybackState,
    fontSize: TextUnit,
    isOneLine: Boolean,
    isSpoken: Boolean,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier.semantics {
            if (isSpoken && playback.status != Status.PLAYING) liveRegion = LiveRegionMode.Polite
        },
    ) {
        if (playback.status == Status.PLAYING) LiveLabel()
        Text(
            text = text,
            color = if (playback.status == Status.FAILED) scheme.error else scheme.onSurfaceVariant,
            fontSize = fontSize,
            maxLines = if (isOneLine) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
            // The marquee itself does not follow the "Remove animations" setting.
            modifier = if (isOneLine && ValueAnimator.areAnimatorsEnabled()) Modifier.basicMarquee() else Modifier,
        )
    }
}

@Composable
private fun LiveLabel() {
    val color = MaterialTheme.colorScheme.error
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
internal fun StopButton(onClick: () -> Unit, iconSize: Dp, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier) {
        Icon(
            painter = painterResource(R.drawable.ic_stop),
            contentDescription = stringResource(R.string.stop),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(iconSize),
        )
    }
}

private const val PLAY_ICON_PART = 0.58f
