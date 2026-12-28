package com.waveskein.presentation.splash

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import kotlinx.coroutines.withTimeoutOrNull

const val SPLASH_TAG = "splash"

private const val OVAL_DURATION_MS = 1600f
private val OVAL_DELAYS_MS = listOf(150f, 400f, 650f)
private const val TEXT_DELAY_MS = 1550f
private const val TEXT_DURATION_MS = 800f
private const val TOTAL_MS = 2350f

/** Soon after the start of each part, and between them. */
private val REHEARSAL_MOMENTS_MS = listOf(20f, 180f, 430f, 680f, 1100f, 1600f, 1900f, TOTAL_MS)
private const val SMOOTH_FRAMES = 3
private const val SLOW_FRAME_NANOS = 40_000_000L
private const val MAX_WAIT_MS = 1_000L
private val OvalEasing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
private val TextEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private const val PULSE_WIDTH = 260f
private const val PULSE_HEIGHT = 48f
private const val PULSE_STROKE = 2.4f
private const val PULSE_PATH =
    "M4 26 H70 l5 -2 l5 6 l6 -10 l5 14 l5 -8 l4 3 H170 l6 -4 l6 10 l7 -22 l8 34 l7 -24 l6 10 l5 -4 H256"

/**
 * The brand animation. It does not wait for the network: the main screen loads behind it.
 * The heavy work of that screen is done while nothing moves here: before the animation, and after [onAnimationEnd].
 */
@Composable
fun SplashScreen(onAnimationEnd: () -> Unit, onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val endAnimation by rememberUpdatedState(onAnimationEnd)
    val finish by rememberUpdatedState(onFinish)
    val isAnimated = remember { ValueAnimator.areAnimatorsEnabled() }
    val time = remember { Animatable(if (isAnimated) 0f else TOTAL_MS) }
    var isRehearsal by remember { mutableStateOf(isAnimated) }
    LaunchedEffect(Unit) {
        if (isAnimated) {
            awaitSmoothFrames(REHEARSAL_MOMENTS_MS.size) { frame ->
                time.snapTo(REHEARSAL_MOMENTS_MS[frame % REHEARSAL_MOMENTS_MS.size])
            }
            time.snapTo(0f)
            isRehearsal = false
            time.animateTo(TOTAL_MS, tween(TOTAL_MS.toInt(), easing = LinearEasing))
        }
        endAnimation()
        if (isAnimated) awaitSmoothFrames()
        finish()
    }

    val textProgress = { TextEasing.progressAt(time.value, TEXT_DELAY_MS, TEXT_DURATION_MS) }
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
                // Its own layer, so that a step of the animation does not draw the background again.
                modifier = Modifier.size(220.dp).graphicsLayer(),
                ovalProgress = { OvalEasing.progressAt(time.value, OVAL_DELAYS_MS[it], OVAL_DURATION_MS) },
                lettersProgress = textProgress,
            )
            Title(textProgress)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp),
        ) {
            Pulse(progress = { time.value / TOTAL_MS })
            Text(
                text = stringResource(R.string.version, BuildConfig.VERSION_NAME),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The first use of every kind of drawing takes long, so the animation is first played once under this cover.
        if (isRehearsal) {
            Spacer(
                Modifier.fillMaxSize().drawBehind { drawSplashBackground(colors.splashBackground, colors.splashMesh) },
            )
        }
    }
}

private fun Easing.progressAt(timeMs: Float, delayMs: Float, durationMs: Float): Float =
    transform(((timeMs - delayMs) / durationMs).coerceIn(0f, 1f))

/** Returns when the main thread has no long work left, or after [MAX_WAIT_MS] on a slow device. */
private suspend fun awaitSmoothFrames(minFrames: Int = 0, onFrame: suspend (index: Int) -> Unit = {}) {
    withTimeoutOrNull(MAX_WAIT_MS) {
        var previous = withFrameNanos { it }
        var smoothFrames = 0
        var frame = 0
        while (smoothFrames < SMOOTH_FRAMES || frame < minFrames) {
            onFrame(frame++)
            val current = withFrameNanos { it }
            smoothFrames = if (current - previous < SLOW_FRAME_NANOS) smoothFrames + 1 else 0
            previous = current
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

/** The line grows once and stays, so nothing moves while the main screen gets ready. */
@Composable
private fun Pulse(progress: () -> Float) {
    val color = WaveSkeinTheme.colors.pulse
    val line = remember { PathParser().parsePathString(PULSE_PATH).toPath() }
    val measure = remember(line) { PathMeasure().also { it.setPath(line, forceClosed = false) } }
    val visible = remember { Path() }
    Canvas(Modifier.size(width = 240.dp, height = 48.dp).graphicsLayer()) {
        scale(size.width / PULSE_WIDTH, size.height / PULSE_HEIGHT, pivot = Offset.Zero) {
            visible.rewind()
            measure.getSegment(0f, measure.length * progress(), visible, startWithMoveTo = true)
            drawPath(visible, color, style = Stroke(PULSE_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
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
