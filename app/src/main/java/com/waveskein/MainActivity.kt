package com.waveskein

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waveskein.data.appearance.withAppLanguage
import com.waveskein.data.playback.Media3RadioPlayer
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.presentation.components.isLargeScreen
import com.waveskein.presentation.main.MainScreen
import com.waveskein.presentation.splash.LocalIsCovered
import com.waveskein.presentation.splash.SplashScreen
import com.waveskein.presentation.theme.WaveSkeinTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val SPLASH_FADE_MS = 250

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var radioPlayer: Media3RadioPlayer

    @Inject
    lateinit var appearance: AppearanceRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(radioPlayer)
        enableEdgeToEdge()
        val isColdStart = isFirstStart
        isFirstStart = false
        setContent {
            val theme by appearance.theme.collectAsStateWithLifecycle()
            val isDark = when (theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }
            LaunchedEffect(isDark) { showSystemBars(isDark) }
            val isAutoRotated by appearance.isAutoRotated.collectAsStateWithLifecycle()
            LaunchedEffect(isAutoRotated) { setRotation(isAutoRotated) }
            WaveSkeinTheme(isDark) {
                var isSplashVisible by rememberSaveable { mutableStateOf(isColdStart) }
                var isSplashMoving by rememberSaveable { mutableStateOf(isColdStart) }
                Box {
                    // The screen is prepared behind the splash, but drawing what nobody sees slows the animation down.
                    Box(Modifier.drawWithContent { if (!isSplashMoving) drawContent() }) {
                        CompositionLocalProvider(LocalIsCovered provides isSplashMoving) {
                            MainScreen(isCovered = isSplashVisible)
                        }
                    }
                    AnimatedVisibility(
                        visible = isSplashVisible,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(SPLASH_FADE_MS)),
                    ) {
                        SplashScreen(
                            onAnimationEnd = { isSplashMoving = false },
                            onFinish = { isSplashVisible = false },
                        )
                    }
                }
            }
        }
    }

    /** The icons of the system bars follow the theme of the app, which may differ from the system one. */
    private fun showSystemBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    /** On a phone on its side the keyboard covers almost everything, so turning is a choice of the user. */
    @SuppressLint("SourceLockedOrientationActivity")
    private fun setRotation(isAutoRotated: Boolean) {
        requestedOrientation = if (isAutoRotated || resources.configuration.isLargeScreen()) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    private companion object {
        /** Lives as long as the process, so the brand animation is shown only on a cold start. */
        var isFirstStart = true
    }
}
