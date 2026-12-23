package com.coding.iperf3client.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val LineWidth = 5.dp
private val TipRadius = 6.dp
private val HaloRadius = 13.dp

/** A slim ring that fills up clockwise from the top, with a glowing dot at its tip. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier) {
    val target = progress.coerceIn(0f, 1f)
    val filled by animateFloatAsState(target, tween(GLIDE_MILLIS, easing = LinearEasing), label = "progress")
    val scheme = MaterialTheme.colorScheme
    val start = scheme.primary
    val middle = scheme.tertiary
    val track = scheme.onSurface.copy(alpha = 0.08f)

    Canvas(modifier.progressSemantics(target)) {
        val radius = size.minDimension / 2 - HaloRadius.toPx()
        val width = LineWidth.toPx()
        drawCircle(track, radius, style = Stroke(width))
        if (filled <= 0f) return@Canvas

        // Turned so that the gradient starts at the top. It comes back to its first color to leave no seam there
        rotate(-90f) {
            drawArc(
                brush = Brush.sweepGradient(listOf(start, middle, start), center),
                startAngle = 0f,
                sweepAngle = 360f * filled,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        rotate(360f * filled) {
            val tip = center - Offset(0f, radius)
            val color = lerp(middle, start, abs(2 * filled - 1))
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f), color.copy(alpha = 0f)), tip, HaloRadius.toPx()), HaloRadius.toPx(), tip)
            drawCircle(color, TipRadius.toPx(), tip)
        }
    }
}
