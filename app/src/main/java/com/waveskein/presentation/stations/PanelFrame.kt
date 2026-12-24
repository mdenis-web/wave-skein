package com.waveskein.presentation.stations

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.launch

private const val PANEL_HEIGHT = 0.6f

/** On a low screen, such as a phone on its side, a part of the height is not enough. */
private val LOW_SCREEN = 480.dp

/** The shared look of the bottom panels. [footer] and [content] receive a function that closes the panel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelFrame(
    @StringRes title: Int,
    onDismiss: () -> Unit,
    footer: @Composable RowScope.(close: () -> Unit) -> Unit,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }
    val isLowScreen = LocalWindowInfo.current.containerDpSize.height < LOW_SCREEN
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = WaveSkeinTheme.colors.sheetMask,
    ) {
        Column(Modifier.fillMaxHeight(if (isLowScreen) 1f else PANEL_HEIGHT)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 8.dp),
            ) {
                Text(
                    text = stringResource(title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(close) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 20.dp)) { content(close) }
            HorizontalDivider()
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 12.dp),
            ) { footer(close) }
        }
    }
}

@Composable
fun ResetButton(@StringRes text: Int, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.heightIn(min = 48.dp),
    ) { Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant) }
}
