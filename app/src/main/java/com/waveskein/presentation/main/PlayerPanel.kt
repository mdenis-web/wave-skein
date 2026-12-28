package com.waveskein.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.domain.model.Station
import com.waveskein.presentation.components.FavoriteButton
import com.waveskein.presentation.components.PlayingCover
import com.waveskein.presentation.components.isLowScreen
import com.waveskein.presentation.stations.stationDetails
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.launch

private val SMALL_PHONE = 700.dp

/** The full player over the whole screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerPanel(
    station: Station,
    playback: PlaybackState,
    isFavorite: Boolean,
    actions: PlayerActions,
    onDismiss: () -> Unit,
) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        sheetMaxWidth = Dp.Unspecified,
        shape = RectangleShape,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = WaveSkeinTheme.colors.sheetMask,
        dragHandle = null,
    ) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Header(onClose = close)
            val info: @Composable (Modifier) -> Unit = { modifier ->
                StationInfo(station, playback, onChooseOther = close, modifier)
            }
            val controls: @Composable () -> Unit = { Controls(playback.status, isFavorite, actions) }
            val cover: @Composable (Dp) -> Unit = { size ->
                PlayingCover(station.faviconUrl, isPlaying = playback.status == Status.PLAYING, size)
            }
            if (isLowScreen()) WideContent(cover, info, controls) else TallContent(cover, info, controls)
        }
    }
}

@Composable
private fun Header(onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        IconButton(onClose) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.player_close), Modifier.size(28.dp))
        }
        Text(
            text = stringResource(R.string.player_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // Keeps the title in the middle.
        Spacer(Modifier.size(48.dp))
    }
}

@Composable
private fun TallContent(
    cover: @Composable (Dp) -> Unit,
    info: @Composable (Modifier) -> Unit,
    controls: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        // On a small phone the buttons must stay visible without scrolling.
        cover(if (LocalWindowInfo.current.containerDpSize.height < SMALL_PHONE) 184.dp else 264.dp)
        info(Modifier)
        controls()
    }
}

@Composable
private fun WideContent(
    cover: @Composable (Dp) -> Unit,
    info: @Composable (Modifier) -> Unit,
    controls: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
    ) {
        cover(200.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
        ) {
            info(Modifier)
            controls()
        }
    }
}

@Composable
private fun StationInfo(
    station: Station,
    playback: PlaybackState,
    onChooseOther: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(station.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        PlayerStatus(playback, fontSize = 15.sp, isOneLine = false, isSpoken = true)
        Text(
            text = stationDetails(station),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        if (playback.status == Status.FAILED) {
            TextButton(onChooseOther) { Text(stringResource(R.string.player_choose_other)) }
        }
    }
}

@Composable
private fun Controls(status: Status, isFavorite: Boolean, actions: PlayerActions) {
    val side = Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        FavoriteButton(isFavorite, actions.onFavoriteClick, side, iconSize = 32.dp)
        PlayButton(status, actions.onToggle, size = 84.dp)
        // The square takes only a half of its icon.
        StopButton(actions.onStop, iconSize = 44.dp, side)
    }
}
