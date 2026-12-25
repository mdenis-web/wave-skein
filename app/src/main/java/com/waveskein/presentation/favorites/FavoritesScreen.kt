package com.waveskein.presentation.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.R
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.ImportResult
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.DismissAfter
import com.waveskein.presentation.components.StationCard
import com.waveskein.presentation.components.Toast
import com.waveskein.presentation.components.ToastAction
import com.waveskein.presentation.stations.rememberNotificationPermissionRequest

/** Narrower cards would cut most station names. */
private val MIN_CARD_WIDTH = 340.dp
private val MAX_NOTICE_WIDTH = 560.dp
private const val NOTICE_MS = 6_000L

/** Undoing needs time to read, decide and reach the button. */
private const val UNDO_MS = 10_000L

@Composable
fun FavoritesScreen(modifier: Modifier = Modifier, viewModel: FavoritesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationPermissionRequest()
    val picker = rememberFavoritesFilePicker(viewModel::onExport, viewModel::onImport, viewModel::onFilePickerMissing)
    val actions = FavoritesActions(
        onPlay = { station ->
            askForNotifications()
            viewModel.onPlay(station)
        },
        onRemove = viewModel::onRemove,
        onExport = picker.chooseExport,
        onImport = picker.chooseImport,
        onUndo = viewModel::onUndo,
        onNoticeDismiss = viewModel::onNoticeDismiss,
    )
    // Reading takes a moment, so there is no loading indicator.
    val loaded = state as? FavoritesUiState.Loaded ?: return
    FavoritesContent(loaded, notice, playback.stationId, actions, modifier)
}

class FavoritesActions(
    val onPlay: (Station) -> Unit = {},
    val onRemove: (Station) -> Unit = {},
    val onExport: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onUndo: (FavoritesNotice.Removed) -> Unit = {},
    val onNoticeDismiss: (FavoritesNotice) -> Unit = {},
)

/** The notice is under the list and not over it, so it never covers the last card. */
@Composable
fun FavoritesContent(
    state: FavoritesUiState.Loaded,
    notice: FavoritesNotice?,
    currentId: String?,
    actions: FavoritesActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f)) {
            if (state.stations.isEmpty()) {
                EmptyFavorites(actions.onImport)
            } else {
                FavoritesGrid(state, currentId, actions)
            }
        }
        if (notice != null) {
            Notice(
                notice = notice,
                actions = actions,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).widthIn(max = MAX_NOTICE_WIDTH),
            )
        }
    }
}

@Composable
private fun FavoritesGrid(state: FavoritesUiState.Loaded, currentId: String?, actions: FavoritesActions) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(MIN_CARD_WIDTH),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Header(actions.onExport, actions.onImport) }
        items(state.stations, key = { it.id }) { station ->
            StationCard(
                station = station,
                isCurrent = station.id == currentId,
                isFavorite = true,
                isUnavailable = station.id in state.unavailableIds,
                onClick = { actions.onPlay(station) },
                onFavoriteClick = { actions.onRemove(station) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun Header(onExport: () -> Unit, onImport: () -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val close = { isMenuOpen = false }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.favorites_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
        )
        Box {
            IconButton(onClick = { isMenuOpen = true }) {
                Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.favorites_more))
            }
            DropdownMenu(
                expanded = isMenuOpen,
                onDismissRequest = close,
                containerColor = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.favorites_export)) },
                    onClick = {
                        close()
                        onExport()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.favorites_import)) },
                    onClick = {
                        close()
                        onImport()
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyFavorites(onImport: () -> Unit) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    CenteredMessage {
        Icon(painterResource(R.drawable.ic_favorite), contentDescription = null, Modifier.size(48.dp), tint = color)
        Text(stringResource(R.string.favorites_empty), color = color, textAlign = TextAlign.Center)
        Button(onClick = onImport) { Text(stringResource(R.string.favorites_import), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun Notice(notice: FavoritesNotice, actions: FavoritesActions, modifier: Modifier = Modifier) {
    val isRemoved = notice is FavoritesNotice.Removed
    val dismiss = { actions.onNoticeDismiss(notice) }
    DismissAfter(notice, if (isRemoved) UNDO_MS else NOTICE_MS, dismiss)
    Toast(
        title = noticeTitle(notice),
        text = noticeText(notice),
        onDismiss = dismiss,
        modifier = modifier,
        icon = if (isRemoved) R.drawable.ic_info else R.drawable.ic_check,
        action = (notice as? FavoritesNotice.Removed)?.let { removed ->
            ToastAction(stringResource(R.string.undo), onClick = { actions.onUndo(removed) })
        },
    )
}

@Composable
private fun noticeTitle(notice: FavoritesNotice): String = when (notice) {
    is FavoritesNotice.Removed -> stringResource(R.string.favorites_removed)

    is FavoritesNotice.Exported ->
        pluralStringResource(R.plurals.favorites_exported, notice.count, notice.count)

    is FavoritesNotice.Imported -> {
        val added = notice.result.added
        if (added == 0) {
            stringResource(R.string.favorites_nothing_new)
        } else {
            pluralStringResource(R.plurals.favorites_imported, added, added)
        }
    }
}

@Composable
private fun noticeText(notice: FavoritesNotice): String = when (notice) {
    is FavoritesNotice.Removed -> notice.favorites.singleOrNull()?.station?.name
        ?: notice.favorites.size.let { pluralStringResource(R.plurals.stations_count, it, it) }

    is FavoritesNotice.Exported -> ""

    is FavoritesNotice.Imported -> importDetails(notice.result)
}

@Composable
private fun importDetails(result: ImportResult): String = listOfNotNull(
    if (result.alreadySaved > 0) stringResource(R.string.favorites_already_saved, result.alreadySaved) else null,
    if (result.skipped > 0) stringResource(R.string.favorites_skipped, result.skipped) else null,
).joinToString("\n")
