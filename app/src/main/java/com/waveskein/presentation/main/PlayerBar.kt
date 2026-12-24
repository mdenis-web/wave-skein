package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.presentation.theme.WaveSkeinTheme

@Composable
internal fun PlayerBar(playback: PlaybackState, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val status = when (playback.status) {
        Status.BUFFERING -> stringResource(R.string.status_buffering)
        Status.FAILED -> stringResource(R.string.status_failed)
        Status.PLAYING -> playback.trackTitle ?: stringResource(R.string.status_playing)
        Status.PAUSED, Status.IDLE -> stringResource(R.string.status_paused)
    }
    Column(modifier.fillMaxWidth().background(WaveSkeinTheme.colors.miniPlayerBackground)) {
        HorizontalDivider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = playback.stationName,
                    color = scheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = status,
                    color = if (playback.status == Status.FAILED) scheme.error else scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
            }
            PlayButton(playback.status, onToggle)
        }
    }
}

@Composable
private fun PlayButton(status: Status, onClick: () -> Unit) {
    val isActive = status == Status.PLAYING || status == Status.BUFFERING
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(WaveSkeinTheme.colors.gradient))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(if (isActive) R.drawable.ic_pause else R.drawable.ic_play),
            contentDescription = stringResource(if (isActive) R.string.pause else R.string.play),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(28.dp),
        )
    }
}
