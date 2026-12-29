package com.waveskein.presentation.settings

import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.waveskein.R
import com.waveskein.presentation.components.CONTACT_EMAIL
import com.waveskein.presentation.disclaimer.DisclaimerText
import com.waveskein.presentation.fakeReports
import com.waveskein.presentation.fakeSettings
import com.waveskein.presentation.theme.WaveSkeinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MailConsentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val opened = mutableListOf<Intent>()

    @Test
    fun letterOpensOnlyAfterConsent() = checkSettingsRow(R.string.settings_contact)

    @Test
    fun reportOpensOnlyAfterConsent() = checkSettingsRow(R.string.settings_report)

    @Test
    fun addressInTheDisclaimerAsksForConsent() {
        // A dialog has its own context, so the text is checked without it.
        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DisclaimerText(onOpenLicenses = {}, onLinkFailed = {})
            }
        }
        checkConsent {
            composeRule.onNodeWithText(context.getString(R.string.disclaimer_removal_body, CONTACT_EMAIL))
                .performScrollTo()
                .performFirstLinkClick()
        }
    }

    private fun checkSettingsRow(@StringRes title: Int) {
        val viewModel = fakeSettings()
        val reports = fakeReports()
        show { SettingsScreen(viewModel = viewModel, reports = reports) }
        checkConsent { composeRule.onNodeWithText(context.getString(title)).performScrollTo().performClick() }
    }

    private fun checkConsent(write: () -> Unit) {
        write()
        composeRule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        composeRule.waitForIdle()
        assertTrue(opened.isEmpty())

        write()
        composeRule.onNodeWithText(context.getString(R.string.consent_agree)).performClick()
        composeRule.waitForIdle()
        val letter = opened.single()
        assertEquals(Intent.ACTION_SENDTO, letter.action)
        val text = letter.data.toString()
        assertTrue(text.startsWith("mailto:$CONTACT_EMAIL"))
        assertTrue(Uri.decode(text).endsWith(context.getString(R.string.consent_mark)))
    }

    private fun show(content: @Composable () -> Unit) = composeRule.setContent {
        val base = LocalContext.current
        val recorder = remember(base) {
            object : ContextWrapper(base) {
                override fun startActivity(intent: Intent) {
                    opened += intent
                }
            }
        }
        CompositionLocalProvider(LocalContext provides recorder) { WaveSkeinTheme(content = content) }
    }
}
