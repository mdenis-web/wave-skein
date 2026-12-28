package com.waveskein.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waveskein.R
import com.waveskein.presentation.theme.WaveSkeinTheme

/** The logo is specified on a 220 x 220 canvas and scales to any size. */
private const val CANVAS = 220f
private const val RADIUS_X = 95f
private const val RADIUS_Y = 55f
private const val STROKE = 9f
private const val LETTERS_SIZE = 42f
private const val LETTERS_START_SCALE = 0.6f
private const val GRADIENT_MIDDLE = 0.55f
private val ROTATIONS = listOf(0f, 60f, -60f)

/**
 * Three interlaced ovals. [ovalProgress] tells how much of each oval is drawn, and [lettersProgress]
 * shows the WS letters; both change from 0 to 1. The letters are unreadable below 48 dp, so they are off by default.
 */
@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    ovalProgress: (index: Int) -> Float = { 1f },
    lettersProgress: () -> Float = { 0f },
) {
    val colors = WaveSkeinTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val lettersStyle = TextStyle(color = colors.logoLetters, fontWeight = FontWeight.ExtraBold)
    // An animation draws it on every frame, so everything that does not change is prepared once.
    Spacer(
        modifier.drawWithCache {
            val unit = size.minDimension / CANVAS
            val (start, middle, end) = colors.logoGradient
            val brush = Brush.linearGradient(
                0f to start,
                GRADIENT_MIDDLE to middle,
                1f to end,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val stroke = Stroke(STROKE * unit, cap = StrokeCap.Round)
            val oval = Path().apply { addOval(ovalBounds(size.center, RADIUS_X * unit, RADIUS_Y * unit)) }
            val measure = PathMeasure().apply { setPath(oval, forceClosed = false) }
            val segments = ROTATIONS.map { Path() }
            val letters = textMeasurer.measure("WS", lettersStyle.copy(fontSize = (LETTERS_SIZE * unit).toSp()))
            onDrawBehind {
                ROTATIONS.forEachIndexed { index, degrees ->
                    val visible = visiblePart(oval, measure, segments[index], ovalProgress(index))
                    if (visible != null) rotate(degrees) { drawPath(visible, brush, style = stroke) }
                }
                drawLetters(letters, lettersProgress())
            }
        },
    )
}

private fun ovalBounds(center: Offset, radiusX: Float, radiusY: Float) =
    Rect(center.x - radiusX, center.y - radiusY, center.x + radiusX, center.y + radiusY)

/** Null when there is nothing to draw yet. [segment] is reused between the frames. */
private fun visiblePart(oval: Path, measure: PathMeasure, segment: Path, progress: Float): Path? = when {
    progress <= 0f -> null

    progress >= 1f -> oval

    else -> segment.apply {
        rewind()
        measure.getSegment(0f, measure.length * progress, this, startWithMoveTo = true)
    }
}

private fun DrawScope.drawLetters(letters: TextLayoutResult, progress: Float) {
    if (progress <= 0f) return
    val topLeft = Offset(center.x - letters.size.width / 2f, center.y - letters.size.height / 2f)
    scale(LETTERS_START_SCALE + (1f - LETTERS_START_SCALE) * progress) {
        drawText(letters, topLeft = topLeft, alpha = progress.coerceAtMost(1f))
    }
}

/** The mark and the name in one line, for the app bar. */
@Composable
fun LogoLockup(modifier: Modifier = Modifier) {
    val appName = stringResource(R.string.app_name)
    val name = buildAnnotatedString {
        withStyle(SpanStyle(MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold)) { append("Wave") }
        withStyle(SpanStyle(MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) { append("Skein") }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = appName },
    ) {
        LogoMark(Modifier.size(56.dp), lettersProgress = { 1f })
        Text(name, fontSize = 28.sp, letterSpacing = (-1.5).sp, maxLines = 1)
    }
}
