package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.presentation.components.StationCover
import com.waveskein.presentation.theme.WaveSkeinTheme

/** The small player above the menu. It is silent for TalkBack while [isCovered] by the full one. */
@Composable
internal fun PlayerBar(
    station: Station,
    playback: PlaybackState,
    actions: PlayerActions,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    isCovered: Boolean = false,
) {
    Column(modifier.fillMaxWidth().background(WaveSkeinTheme.colors.miniPlayerBackground)) {
        HorizontalDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.player_open), onClick = onOpen)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        ) {
            StationCover(station.faviconUrl, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PlayerStatus(playback, fontSize = 12.sp, isOneLine = true, isSpoken = !isCovered)
            }
            PlayButton(playback.status, actions.onToggle, size = 48.dp)
            StopButton(actions.onStop, iconSize = 32.dp)
        }
    }
}
