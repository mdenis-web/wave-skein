package com.waveskein.presentation.settings

import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.BuildConfig
import com.waveskein.R
import com.waveskein.domain.model.AlertVoice
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.presentation.components.CONTACT_EMAIL
import com.waveskein.presentation.components.DismissAfter
import com.waveskein.presentation.components.LogoMark
import com.waveskein.presentation.components.MailConsentDialog
import com.waveskein.presentation.components.SOURCE_CODE_URL
import com.waveskein.presentation.components.Toast
import com.waveskein.presentation.components.openPage
import com.waveskein.presentation.components.writeEmail
import com.waveskein.presentation.disclaimer.DisclaimerReader
import com.waveskein.presentation.disclaimer.LegalDocument
import com.waveskein.presentation.licenses.LicensesDialog
import kotlinx.coroutines.launch

private val MAX_WIDTH = 640.dp
private const val NOTICE_MS = 6_000L

private enum class SettingsDialog { THEME, LANGUAGE, ALERT_VOICE, CLEAR_CACHE, DISCLAIMER, LICENSES, CONTACT, REPORT }

@get:StringRes
private val AppTheme.title: Int
    get() = when (this) {
        AppTheme.SYSTEM -> R.string.settings_as_system
        AppTheme.LIGHT -> R.string.settings_theme_light
        AppTheme.DARK -> R.string.settings_theme_dark
    }

@get:StringRes
private val AlertVoice.title: Int
    get() = when (this) {
        AlertVoice.OFF -> R.string.settings_voice_off
        AlertVoice.FEMALE -> R.string.settings_voice_female
        AlertVoice.MALE -> R.string.settings_voice_male
    }

/** Every language is written in itself, so that it can be found after a wrong choice. */
@get:StringRes
private val AppLanguage.title: Int
    get() = when (this) {
        AppLanguage.SYSTEM -> R.string.settings_as_system
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.RUSSIAN -> R.string.language_russian
    }

@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    var unsentReport by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reportSubject = stringResource(R.string.report_subject)
    LaunchedEffect(Unit) { viewModel.onOpen() }

    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                AppearanceSection(viewModel, onOpen = { dialog = it })
                PlaybackSection(viewModel, onOpen = { dialog = it })
                DataSection(viewModel, onOpen = { dialog = it })
                AboutSection(viewModel, onOpen = { dialog = it })
            }
        }
        Notice(viewModel)
    }

    when (val opened = dialog) {
        null -> Unit

        SettingsDialog.CONTACT -> MailConsentDialog(
            onAgree = { if (!context.writeEmail()) viewModel.onLinkFailed() },
            onLinkFailed = viewModel::onLinkFailed,
            onDismiss = { dialog = null },
        )

        SettingsDialog.REPORT -> MailConsentDialog(
            onAgree = {
                scope.launch {
                    val report = context.errorReport(viewModel.lastErrors())
                    if (context.writeEmail(reportSubject, report)) viewModel.onReportTaken() else unsentReport = report
                }
            },
            onLinkFailed = viewModel::onLinkFailed,
            onDismiss = { dialog = null },
        )

        else -> OpenedDialog(opened, viewModel, onClose = { dialog = null })
    }
    unsentReport?.let { ReportTextDialog(it, viewModel::onReportTaken, onDismiss = { unsentReport = null }) }
}

@Composable
private fun AppearanceSection(viewModel: SettingsViewModel, onOpen: (SettingsDialog) -> Unit) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    Section(R.string.settings_appearance) {
        SettingRow(
            title = stringResource(R.string.settings_theme),
            text = stringResource(theme.title),
            onClick = { onOpen(SettingsDialog.THEME) },
        )
        SettingRow(
            title = stringResource(R.string.settings_language),
            text = stringResource(currentLanguage(viewModel).title),
            onClick = { onOpen(SettingsDialog.LANGUAGE) },
        )
    }
}

@Composable
private fun PlaybackSection(viewModel: SettingsViewModel, onOpen: (SettingsDialog) -> Unit) {
    val voice by viewModel.alertVoice.collectAsStateWithLifecycle()
    Section(R.string.settings_playback) {
        SettingRow(
            title = stringResource(R.string.settings_voice),
            text = stringResource(voice.title),
            onClick = { onOpen(SettingsDialog.ALERT_VOICE) },
        )
    }
}

@Composable
private fun DataSection(viewModel: SettingsViewModel, onOpen: (SettingsDialog) -> Unit) {
    val context = LocalContext.current
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val hasHistory by viewModel.hasHistory.collectAsStateWithLifecycle()
    Section(R.string.settings_data) {
        SettingRow(
            title = stringResource(R.string.settings_clear_cache),
            text = when (val bytes = cacheBytes) {
                null -> ""
                0L -> stringResource(R.string.settings_cache_empty)
                else -> stringResource(R.string.settings_cache_size, Formatter.formatShortFileSize(context, bytes))
            },
            onClick = { onOpen(SettingsDialog.CLEAR_CACHE) },
            enabled = cacheBytes != 0L,
        )
        SettingRow(
            title = stringResource(R.string.settings_clear_history),
            text = if (hasHistory) "" else stringResource(R.string.settings_history_empty),
            onClick = viewModel::onClearHistory,
            enabled = hasHistory,
        )
    }
}

@Composable
private fun AboutSection(viewModel: SettingsViewModel, onOpen: (SettingsDialog) -> Unit) {
    val context = LocalContext.current
    val openPage: (String) -> Unit = { url -> if (!context.openPage(url)) viewModel.onLinkFailed() }
    Section(R.string.settings_about) {
        AppInfo()
        SettingRow(stringResource(R.string.disclaimer_title), onClick = { onOpen(SettingsDialog.DISCLAIMER) })
        LegalDocument.entries.forEach { document ->
            val url = stringResource(document.url)
            SettingRow(stringResource(document.title), onClick = { openPage(url) })
        }
        SettingRow(stringResource(R.string.licenses_title), onClick = { onOpen(SettingsDialog.LICENSES) })
        SettingRow(
            title = stringResource(R.string.settings_source_code),
            text = stringResource(R.string.settings_source_code_text),
            onClick = { openPage(SOURCE_CODE_URL) },
        )
        SettingRow(
            title = stringResource(R.string.settings_contact),
            text = CONTACT_EMAIL,
            onClick = { onOpen(SettingsDialog.CONTACT) },
        )
        SettingRow(
            title = stringResource(R.string.settings_report),
            text = stringResource(R.string.settings_report_text),
            onClick = { onOpen(SettingsDialog.REPORT) },
        )
    }
}

@Composable
private fun AppInfo() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(16.dp).semantics(mergeDescendants = true) {},
    ) {
        LogoMark(Modifier.size(56.dp), lettersProgress = { 1f })
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.app_name), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = stringResource(R.string.version, BuildConfig.VERSION_NAME),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.about_age), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OpenedDialog(dialog: SettingsDialog, viewModel: SettingsViewModel, onClose: () -> Unit) {
    val activity = LocalActivity.current
    when (dialog) {
        SettingsDialog.THEME -> ChoiceDialog(
            title = R.string.settings_theme,
            options = AppTheme.entries.map { it to stringResource(it.title) },
            selected = viewModel.theme.collectAsStateWithLifecycle().value,
            onSelect = viewModel::onThemeChange,
            onDismiss = onClose,
        )

        SettingsDialog.LANGUAGE -> ChoiceDialog(
            title = R.string.settings_language,
            options = AppLanguage.entries.map { it to stringResource(it.title) },
            selected = currentLanguage(viewModel),
            onSelect = { language ->
                viewModel.onLanguageChange(language)
                // Newer versions of Android restart the activity themselves.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
            },
            onDismiss = onClose,
        )

        SettingsDialog.ALERT_VOICE -> ChoiceDialog(
            title = R.string.settings_voice,
            options = AlertVoice.entries.map { it to stringResource(it.title) },
            selected = viewModel.alertVoice.collectAsStateWithLifecycle().value,
            onSelect = viewModel::onAlertVoiceChange,
            onDismiss = onClose,
        )

        SettingsDialog.CLEAR_CACHE ->
            ClearCacheDialog(remember { viewModel.isOnline }, viewModel::onClearCache, onClose)

        SettingsDialog.DISCLAIMER -> DisclaimerReader(onClose, viewModel::onLinkFailed)

        SettingsDialog.LICENSES -> LicensesDialog(onClose)

        // They write a letter, so the screen itself shows them.
        SettingsDialog.CONTACT, SettingsDialog.REPORT -> Unit
    }
}

@Composable
private fun currentLanguage(viewModel: SettingsViewModel): AppLanguage =
    remember(LocalConfiguration.current) { viewModel.language() }

@Composable
private fun Notice(viewModel: SettingsViewModel) {
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val current = notice ?: return
    DismissAfter(current, NOTICE_MS, viewModel::onNoticeDismiss)
    Toast(
        title = when (current) {
            SettingsNotice.CACHE_CLEARED -> stringResource(R.string.settings_cache_cleared)
            SettingsNotice.HISTORY_CLEARED -> stringResource(R.string.settings_history_cleared)
        },
        text = "",
        onDismiss = viewModel::onNoticeDismiss,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).widthIn(max = MAX_WIDTH),
        icon = R.drawable.ic_check,
    )
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) { Column(content = content) }
    }
}

@Composable
private fun SettingRow(title: String, onClick: () -> Unit, text: String = "", enabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
        )
        if (text.isNotEmpty()) {
            Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = scheme.onSurfaceVariant)
        }
    }
}
