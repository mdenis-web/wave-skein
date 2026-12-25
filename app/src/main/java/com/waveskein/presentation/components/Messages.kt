package com.waveskein.presentation.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.waveskein.R
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorCategory
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.delay

private val ToastShape = RoundedCornerShape(16.dp)
private val DialogShape = RoundedCornerShape(22.dp)

@get:StringRes
val AppError.title: Int
    get() = when (this) {
        AppError.NO_CONNECTION -> R.string.error_offline_title
        AppError.DIRECTORY_UNAVAILABLE -> R.string.error_directory_title
        AppError.STATION_UNAVAILABLE -> R.string.error_station_title
        AppError.EXPORT_FAILED -> R.string.error_export_title
        AppError.IMPORT_FAILED -> R.string.error_import_title
        AppError.IMPORT_WRONG_FILE -> R.string.error_import_file_title
        AppError.STATION_HIDDEN -> R.string.error_hidden_title
        AppError.NO_APP_FOR_LINK -> R.string.error_link_title
        AppError.PLAYER_UNAVAILABLE -> R.string.error_player_title
    }

@get:StringRes
val AppError.text: Int
    get() = when (this) {
        AppError.NO_CONNECTION -> R.string.error_offline_text
        AppError.DIRECTORY_UNAVAILABLE -> R.string.error_directory_text
        AppError.STATION_UNAVAILABLE -> R.string.error_station_text
        AppError.EXPORT_FAILED -> R.string.error_export_text
        AppError.IMPORT_FAILED -> R.string.error_import_text
        AppError.IMPORT_WRONG_FILE -> R.string.error_import_file_text
        AppError.STATION_HIDDEN -> R.string.error_hidden_text
        AppError.NO_APP_FOR_LINK -> R.string.error_link_text
        AppError.PLAYER_UNAVAILABLE -> R.string.error_player_text
    }

/** A message that does not block the screen. */
@Composable
fun Toast(error: AppError, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val isInfo = error.category == ErrorCategory.INFO
    Toast(
        title = stringResource(error.title),
        text = stringResource(error.text),
        onDismiss = onDismiss,
        modifier = modifier,
        icon = if (isInfo) R.drawable.ic_info else R.drawable.ic_error,
        color = if (isInfo) WaveSkeinTheme.colors.info else MaterialTheme.colorScheme.error,
    )
}

/** The [action] is a button under the text. */
@Composable
fun Toast(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_info,
    color: Color = WaveSkeinTheme.colors.info,
    action: ToastAction? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = ToastShape,
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color))
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(start = 12.dp).size(24.dp),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = if (action == null) 12.dp else 0.dp),
            ) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (text.isNotEmpty()) {
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (action != null) {
                    TextButton(action.onClick, contentPadding = PaddingValues(end = 12.dp)) {
                        Text(action.label, fontWeight = FontWeight.Bold)
                    }
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.close),
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

class ToastAction(val label: String, val onClick: () -> Unit)

/** Closes a message after [timeMs], or later when the user asked the system for more time to read and act. */
@Composable
fun DismissAfter(message: Any, timeMs: Long, onDismiss: () -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(message) {
        val recommendedMs = accessibility?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = timeMs,
            containsIcons = true,
            containsText = true,
            containsControls = true,
        )
        delay(recommendedMs ?: timeMs)
        dismiss()
    }
}

/** A message that blocks the app until the user closes it with the button. */
@Composable
fun CriticalDialog(error: AppError, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = WaveSkeinTheme.colors
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = DialogShape,
            color = scheme.surface,
            border = BorderStroke(1.dp, colors.criticalBorder),
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.criticalSoft, CircleShape)
                        .border(1.5.dp, colors.criticalBorder, CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_warning),
                        contentDescription = null,
                        tint = scheme.error,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Text(
                    text = stringResource(error.title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(error.text),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
