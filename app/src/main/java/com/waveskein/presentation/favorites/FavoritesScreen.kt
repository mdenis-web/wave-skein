package com.waveskein.presentation.favorites

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.waveskein.R
import com.waveskein.presentation.components.CenteredMessage

/** Shows only the empty state until favorites are stored. */
@Composable
fun FavoritesScreen(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    CenteredMessage(modifier) {
        Icon(painterResource(R.drawable.ic_favorite), contentDescription = null, Modifier.size(48.dp), tint = color)
        Text(stringResource(R.string.favorites_empty), color = color, textAlign = TextAlign.Center)
    }
}
