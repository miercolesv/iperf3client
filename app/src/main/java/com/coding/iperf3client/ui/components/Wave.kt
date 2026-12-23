package com.coding.iperf3client.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/**
 * How long to take from one report of a running test to the next. A little more than the half
 * second between them, so that a late one does not cause a halt.
 */
internal const val GLIDE_MILLIS = 650

private const val MILLIS_PER_WAVE = 2000
private const val FULL_TURN = (2 * PI).toFloat()

/** The motion of a wave. Meant to be read while drawing, so that a frame never recomposes anything. */
class Wave(strength: State<Float>, phase: State<Float>) {
    /** From 0 for a flat line to 1 for the full height. */
    val strength by strength

    /** How far the wave has rolled on, in wavelengths. */
    val phase by phase
}

/** A wave that rolls on for good, and that rises and settles as [isWaving] changes. */
@Composable
fun rememberWave(isWaving: Boolean): Wave {
    val strength = animateFloatAsState(
        if (isWaving) 1f else 0f,
        MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "wave strength",
    )
    val phase = rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MILLIS_PER_WAVE, easing = LinearEasing)),
        label = "wave phase",
    )
    return remember(strength, phase) { Wave(strength, phase) }
}

/**
 * Lets a wave roll along the line through these points, which have to run from left to right. Both
 * ends stay where they are, and nothing sinks below [floor].
 */
fun List<Offset>.waving(length: Float, height: Float, phase: Float, floor: Float): List<Offset> {
    val start = first().x
    val end = last().x
    return map { point ->
        val nearness = (min(point.x - start, end - point.x) / length).coerceIn(0f, 1f)
        // Eases in and out, since a plain ramp would show as a bend
        val taper = nearness * nearness * (3 - 2 * nearness)
        val lift = height * taper * sin(FULL_TURN * (point.x / length - phase))
        Offset(point.x, (point.y + lift).coerceAtMost(floor))
    }
}

/**
 * Rounds off the line through these points, which have to run from left to right, by adding more of
 * them until none are further apart than [detail]. The curve still goes through every original
 * point and never swings past them, so it shows no speed that was not measured.
 */
fun List<Offset>.curved(detail: Float): List<Offset> {
    if (size < 3) return zipWithNext().flatMap { (from, to) -> between(from, to, null, null, detail) } + takeLast(1)
    val slopes = List(size) { index -> slopeAt(index) }
    return indices.drop(1).flatMap { between(this[it - 1], this[it], slopes[it - 1], slopes[it], detail) } + last()
}

/** Steffen's method, which keeps the curve between its points from overshooting them. */
private fun List<Offset>.slopeAt(index: Int): Float {
    val before = getOrNull(index - 1)?.let { slope(it, this[index]) }
    val after = getOrNull(index + 1)?.let { slope(this[index], it) }
    if (before == null || after == null) return before ?: after ?: 0f
    if (before * after <= 0f) return 0f
    val widthBefore = this[index].x - this[index - 1].x
    val widthAfter = this[index + 1].x - this[index].x
    val mean = (before * widthAfter + after * widthBefore) / (widthBefore + widthAfter)
    return sign(before) * minOf(2 * abs(before), 2 * abs(after), abs(mean))
}

private fun slope(from: Offset, to: Offset): Float = if (to.x > from.x) (to.y - from.y) / (to.x - from.x) else 0f

/** The curve from one point up to, but not including, the next. A missing slope means a straight line. */
private fun between(from: Offset, to: Offset, startSlope: Float?, endSlope: Float?, detail: Float): List<Offset> {
    val width = to.x - from.x
    val straight = slope(from, to)
    val start = (startSlope ?: straight) * width
    val end = (endSlope ?: straight) * width
    val steps = ceil(width / detail).toInt().coerceAtLeast(1)
    return List(steps) { step ->
        val t = step.toFloat() / steps
        val t2 = t * t
        val t3 = t2 * t
        Offset(
            x = from.x + width * t,
            y = (2 * t3 - 3 * t2 + 1) * from.y + (t3 - 2 * t2 + t) * start + (3 * t2 - 2 * t3) * to.y + (t3 - t2) * end,
        )
    }
}
