package com.waveskein.presentation.favorites

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import java.time.LocalDate
import timber.log.Timber

private const val JSON_TYPE = "application/json"

/** Some file apps do not know JSON and give it a general type. */
private val READABLE_TYPES = arrayOf(JSON_TYPE, "text/plain", "application/octet-stream")

class FavoritesFilePicker(val chooseExport: () -> Unit, val chooseImport: () -> Unit)

/** Opens the system file picker. Nothing happens when the user closes it without a choice. */
@Composable
fun rememberFavoritesFilePicker(
    onExport: (fileUri: String) -> Unit,
    onImport: (fileUri: String) -> Unit,
    onMissing: (isExport: Boolean) -> Unit,
): FavoritesFilePicker {
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(JSON_TYPE)) { uri ->
        if (uri != null) onExport(uri.toString())
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImport(uri.toString())
    }
    return FavoritesFilePicker(
        chooseExport = {
            openPicker(onMissing = { onMissing(true) }) { export.launch("waveskein-favorites-${LocalDate.now()}.json") }
        },
        chooseImport = { openPicker(onMissing = { onMissing(false) }) { import.launch(READABLE_TYPES) } },
    )
}

private fun openPicker(onMissing: () -> Unit, open: () -> Unit) {
    try {
        open()
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "No file picker")
        onMissing()
    }
}
