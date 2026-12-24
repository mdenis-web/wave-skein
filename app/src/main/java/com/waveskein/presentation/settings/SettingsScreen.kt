package com.waveskein.presentation.settings

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.waveskein.BuildConfig
import com.waveskein.R
import com.waveskein.presentation.components.CenteredMessage
import com.waveskein.presentation.components.LogoMark

/** Shows only the app version until there are settings to change. */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    CenteredMessage(modifier) {
        LogoMark(Modifier.size(120.dp), lettersProgress = { 1f })
        Text(
            text = stringResource(R.string.version, BuildConfig.VERSION_NAME),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
