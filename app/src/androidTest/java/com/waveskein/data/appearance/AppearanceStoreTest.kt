package com.waveskein.data.appearance

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.waveskein.R
import com.waveskein.domain.model.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Newer versions of Android change the language themselves. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(maxSdkVersion = Build.VERSION_CODES.S_V2)
class AppearanceStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = AppearanceStore(context)

    @After
    fun tearDown() = store.setLanguage(AppLanguage.SYSTEM)

    @Test
    fun chosenLanguageIsUsedAndTextSizeStays() {
        store.setLanguage(AppLanguage.RUSSIAN)
        val russian = context.withAppLanguage()

        assertEquals("Настройки", russian.getString(R.string.nav_settings))
        assertEquals(context.resources.configuration.fontScale, russian.resources.configuration.fontScale)
        assertEquals(AppLanguage.RUSSIAN, store.language())

        store.setLanguage(AppLanguage.ENGLISH)
        assertEquals("Settings", context.withAppLanguage().getString(R.string.nav_settings))
    }
}
