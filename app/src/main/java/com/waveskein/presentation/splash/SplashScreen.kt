package com.waveskein.presentation.splash

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.BuildConfig
import com.waveskein.R
import com.waveskein.presentation.components.LogoMark
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val SPLASH_TAG = "splash"

private const val OVAL_DURATION_MS = 1600
private val OVAL_DELAYS_MS = listOf(150, 400, 650)
private const val TEXT_DELAY_MS = 1550
private const val TEXT_DURATION_MS = 800
private const val TOTAL_MS = 2400L
private const val PULSE_DURATION_MS = 2000
private val OvalEasing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
private val TextEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private const val PULSE_WIDTH = 260f
private const val PULSE_HEIGHT = 48f
private const val PULSE_STROKE = 2.4f
private const val PULSE_PATH =
    "M4 26 H70 l5 -2 l5 6 l6 -10 l5 14 l5 -8 l4 3 H170 l6 -4 l6 10 l7 -22 l8 34 l7 -24 l6 10 l5 -4 H256"

/** The brand animation. It does not wait for the network: the main screen loads behind it. */
@Composable
fun SplashScreen(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val finish by rememberUpdatedState(onFinish)
    val isAnimated = remember { ValueAnimator.areAnimatorsEnabled() }
    val ovals = remember { OVAL_DELAYS_MS.map { Animatable(if (isAnimated) 0f else 1f) } }
    val text = remember { Animatable(if (isAnimated) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (isAnimated) {
            ovals.forEachIndexed { index, oval ->
                launch { oval.animateTo(1f, tween(OVAL_DURATION_MS, OVAL_DELAYS_MS[index], OvalEasing)) }
            }
            launch { text.animateTo(1f, tween(TEXT_DURATION_MS, TEXT_DELAY_MS, TextEasing)) }
            delay(TOTAL_MS)
        }
        finish()
    }

    val colors = WaveSkeinTheme.colors
    Box(
        modifier
            .fillMaxSize()
            // The screen behind is already active, so touches must not reach it.
            .pointerInput(Unit) {}
            .drawBehind { drawSplashBackground(colors.splashBackground, colors.splashMesh) }
            .clearAndSetSemantics { testTag = SPLASH_TAG },
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            LogoMark(
                modifier = Modifier.size(220.dp),
                ovalProgress = { ovals[it].value },
                lettersProgress = { text.value },
            )
            Title(progress = { text.value })
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp),
        ) {
            Pulse(isAnimated)
            Text(
                text = stringResource(R.string.version, BuildConfig.VERSION_NAME),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Title(progress: () -> Float) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            alpha = progress().coerceIn(0f, 1f)
            translationY = (1f - progress()) * 12.dp.toPx()
        },
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Wave", color = scheme.onBackground, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
        Text("Skein", color = scheme.primary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Text(
            text = stringResource(R.string.tagline),
            color = scheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
private fun Pulse(isAnimated: Boolean) {
    val color = WaveSkeinTheme.colors.pulse
    val line = remember { PathParser().parsePathString(PULSE_PATH).toPath() }
    val transition = rememberInfiniteTransition(label = "pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(PULSE_DURATION_MS, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(Modifier.size(width = 240.dp, height = 48.dp)) {
        scale(size.width / PULSE_WIDTH, size.height / PULSE_HEIGHT, pivot = Offset.Zero) {
            // In the first half the line grows from the left, in the second half its tail catches up.
            val visible = if (isAnimated) line.segment((phase - 1f).coerceAtLeast(0f), phase.coerceAtMost(1f)) else line
            drawPath(visible, color, style = Stroke(PULSE_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun Path.segment(from: Float, to: Float): Path {
    val measure = PathMeasure().also { it.setPath(this, forceClosed = false) }
    return Path().also { measure.getSegment(from * measure.length, to * measure.length, it, startWithMoveTo = true) }
}

private fun DrawScope.drawSplashBackground(background: List<Color>, mesh: Color) {
    drawRect(Brush.verticalGradient(background))
    if (mesh.alpha == 0f) return
    val step = 40.dp.toPx()
    generateSequence(0f) { it + step }.takeWhile { it < size.width }.forEach {
        drawLine(mesh, Offset(it, 0f), Offset(it, size.height), 1.dp.toPx())
    }
    generateSequence(0f) { it + step }.takeWhile { it < size.height }.forEach {
        drawLine(mesh, Offset(0f, it), Offset(size.width, it), 1.dp.toPx())
    }
}
