package com.coding.iperf3client.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val StrokeWidth = 8.dp
private val Amplitude = 7.dp
private val Wavelength = 40.dp
private val Gap = 8.dp
private const val MILLIS_PER_WAVE = 1200
private const val POINTS_PER_WAVE = 20
private const val FULL_TURN = (2 * PI).toFloat()

/**
 * A ring that fills up clockwise from the top. The filled part is a wave rolling towards its tip,
 * which settles into a plain arc while [isWaving] is off.
 */
@Composable
fun WavyRing(progress: Float, isWaving: Boolean, modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    val filled by animateFloatAsState(progress.coerceIn(0f, 1f), motion.slowEffectsSpec(), label = "progress")
    val strength by animateFloatAsState(if (isWaving) 1f else 0f, motion.slowEffectsSpec(), label = "strength")
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MILLIS_PER_WAVE, easing = LinearEasing)),
        label = "phase",
    )
    val color = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val wave = remember { Path() }

    Canvas(modifier.progressSemantics(progress.coerceIn(0f, 1f))) {
        val stroke = Stroke(StrokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val radius = size.minDimension / 2 - Amplitude.toPx() - stroke.width / 2
        val length = filled * FULL_TURN * radius

        // The gap has to clear the round caps on both of its sides as well
        val gapDegrees = if (length > 0f) (Gap.toPx() + stroke.width) / (FULL_TURN * radius) * 360f else 0f
        val trackDegrees = 360f * (1 - filled) - 2 * gapDegrees
        if (trackDegrees > 0f) {
            drawArc(
                color = trackColor,
                startAngle = -90f + 360f * filled + gapDegrees,
                sweepAngle = trackDegrees,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = stroke,
            )
        }
        if (length > 0f) {
            wave.trace(center, radius, length, Wavelength.toPx(), Amplitude.toPx() * strength, phase)
            drawPath(wave, color, style = stroke)
        }
    }
}

private fun Path.trace(center: Offset, radius: Float, length: Float, wavelength: Float, amplitude: Float, phase: Float) {
    rewind()
    val steps = (length / wavelength * POINTS_PER_WAVE).toInt().coerceAtLeast(POINTS_PER_WAVE)
    for (step in 0..steps) {
        val distance = length * step / steps
        // Both ends rest on the ring, so that the wave does not make them jump about
        val taper = (min(distance, length - distance) / wavelength).coerceAtMost(1f)
        val offset = amplitude * taper * sin(FULL_TURN * (distance / wavelength - phase))
        val angle = distance / radius - FULL_TURN / 4
        val x = center.x + (radius + offset) * cos(angle)
        val y = center.y + (radius + offset) * sin(angle)
        if (step == 0) moveTo(x, y) else lineTo(x, y)
    }
}
