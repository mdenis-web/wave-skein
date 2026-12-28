package com.waveskein.presentation.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.waveskein.presentation.theme.WaveSkeinTheme
import kotlin.math.PI
import kotlin.math.sin

private const val PERIOD_NANOS = 9_000_000_000f
private const val CALM_MS = 700

/** The height of the waves while nothing is playing. */
private const val CALM_SWING = 0.3f
private const val POINTS = 48
private const val FILL_ALPHA = 0.22f

/**
 * All sizes are parts of the picture. [turns] is how many times the wave passes in one period: a whole number,
 * so that the period repeats without a jump. A negative one moves to the other side.
 */
private class Wave(val level: Float, val height: Float, val length: Float, val turns: Int, val shift: Float)

private val WAVES = listOf(
    Wave(level = 0.42f, height = 0.13f, length = 1.3f, turns = 1, shift = 0f),
    Wave(level = 0.56f, height = 0.11f, length = 0.95f, turns = -2, shift = 0.35f),
    Wave(level = 0.70f, height = 0.09f, length = 0.75f, turns = 3, shift = 0.7f),
)

/** Waves in the colors of the logo. They stop and calm down when [isMoving] is false. */
@Composable
fun SoundWaves(isMoving: Boolean, modifier: Modifier = Modifier) {
    val isAnimated = remember { ValueAnimator.areAnimatorsEnabled() }
    var phase by remember { mutableFloatStateOf(0f) }
    val swing by animateFloatAsState(if (isMoving) 1f else CALM_SWING, tween(CALM_MS), label = "swing")
    LaunchedEffect(isMoving) {
        if (!isMoving || !isAnimated) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                phase = (phase + (now - last) / PERIOD_NANOS) % 1f
                last = now
            }
        }
    }
    val colors = WaveSkeinTheme.colors.logoGradient
    // Only the drawing depends on the phase, so a frame does not compose anything.
    Canvas(modifier) { WAVES.forEach { drawWave(it, Brush.horizontalGradient(colors), phase, swing) } }
}

private fun DrawScope.drawWave(wave: Wave, brush: Brush, phase: Float, swing: Float) {
    val line = Path()
    repeat(POINTS + 1) { index ->
        val part = index / POINTS.toFloat()
        val angle = 2 * PI.toFloat() * (part / wave.length + wave.turns * phase + wave.shift)
        val point = Offset(part * size.width, (wave.level + wave.height * swing * sin(angle)) * size.height)
        if (index == 0) line.moveTo(point.x, point.y) else line.lineTo(point.x, point.y)
    }
    val water = Path().apply {
        addPath(line)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(water, brush, alpha = FILL_ALPHA)
    drawPath(line, brush, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
}
