package com.waveskein.presentation.licenses

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.waveskein.R
import com.waveskein.presentation.components.ScreenDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The build writes the list of libraries to resources, so it is always complete. */
@Composable
fun LicensesDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val libraries by produceState(emptyList<Library>()) { value = context.readLibraries() }
    var opened by remember { mutableStateOf<Library?>(null) }
    ScreenDialog(onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 20.dp)) {
                    Text(
                        text = stringResource(R.string.licenses_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(onClose) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) }
                }
                HorizontalDivider()
                LazyColumn(Modifier.fillMaxSize()) {
                    items(libraries, key = { it.uniqueId }) { library -> LibraryRow(library) { opened = library } }
                }
            }
        }
    }
    opened?.let { library -> LicenseText(library, onClose = { opened = null }) }
}

@Composable
private fun LibraryRow(library: Library, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(library.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text = listOf(library.uniqueId, library.artifactVersion.orEmpty(), library.licenseNames())
                .filter { it.isNotEmpty() }
                .joinToString(" · "),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LicenseText(library: Library, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClose) { Text(stringResource(R.string.close)) } },
        title = { Text(library.name, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                text = library.licenses.joinToString("\n\n") { it.licenseContent ?: it.name },
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
    )
}

private fun Library.licenseNames() = licenses.joinToString { it.name }

private suspend fun Context.readLibraries(): List<Library> = withContext(Dispatchers.IO) {
    val json = resources.openRawResource(R.raw.aboutlibraries).use { it.readBytes().decodeToString() }
    Libs.Builder().withJson(json).build().libraries.sortedBy { it.name.lowercase() }
}
