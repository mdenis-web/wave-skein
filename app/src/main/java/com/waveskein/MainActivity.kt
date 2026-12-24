package com.waveskein

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.waveskein.data.playback.Media3RadioPlayer
import com.waveskein.presentation.main.MainScreen
import com.waveskein.presentation.splash.SplashScreen
import com.waveskein.presentation.theme.WaveSkeinTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val SPLASH_FADE_MS = 250

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var radioPlayer: Media3RadioPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(radioPlayer)
        enableEdgeToEdge()
        val isColdStart = isFirstStart
        isFirstStart = false
        setContent {
            WaveSkeinTheme {
                var isSplashVisible by rememberSaveable { mutableStateOf(isColdStart) }
                Box {
                    MainScreen(isCovered = isSplashVisible)
                    AnimatedVisibility(
                        visible = isSplashVisible,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(SPLASH_FADE_MS)),
                    ) {
                        SplashScreen(onFinish = { isSplashVisible = false })
                    }
                }
            }
        }
    }

    private companion object {
        /** Lives as long as the process, so the brand animation is shown only on a cold start. */
        var isFirstStart = true
    }
}
