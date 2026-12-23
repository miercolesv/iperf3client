package com.coding.iperf3client.ui.components

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.coding.iperf3client.ui.theme.isDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A glow that circles around [center], both as fractions of the screen. */
private class Glow(val center: Offset, val orbit: Float, val radius: Float, val speed: Int, val phase: Float)

private val glows = listOf(
    Glow(Offset(0.15f, 0.10f), orbit = 0.12f, radius = 0.75f, speed = 1, phase = 0f),
    Glow(Offset(0.95f, 0.40f), orbit = 0.10f, radius = 0.65f, speed = -1, phase = 1.7f),
    Glow(Offset(0.20f, 0.85f), orbit = 0.14f, radius = 0.80f, speed = 1, phase = 3.9f),
)

private const val SECONDS_PER_TURN = 45f
private const val FULL_TURN = (2 * PI).toFloat()

/**
 * Soft glows drifting behind the content.
 *
 * @param moving Whether they drift. They hold still where they are otherwise, as they always do
 *   when animations are turned off in the system settings.
 */
@Composable
fun AnimatedBackground(moving: Boolean, modifier: Modifier = Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    if (moving && ValueAnimator.areAnimatorsEnabled()) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    angle = (angle + (now - last) / 1e9f / SECONDS_PER_TURN * FULL_TURN) % FULL_TURN
                    last = now
                }
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    // The lighter accents of a dark scheme would turn gray against its background
    val colors = if (MaterialTheme.isDark) {
        listOf(scheme.primaryContainer, scheme.tertiaryContainer, scheme.primaryContainer).map { it.copy(alpha = 0.6f) }
    } else {
        listOf(scheme.primary, scheme.tertiary, scheme.primary).map { it.copy(alpha = 0.22f) }
    }
    Spacer(
        modifier
            .fillMaxSize()
            // The angle is only read while drawing, so a frame never recomposes anything
            .drawBehind {
                drawRect(scheme.background)
                glows.forEachIndexed { index, glow ->
                    val turn = angle * glow.speed + glow.phase
                    val center = Offset(
                        x = (glow.center.x + glow.orbit * cos(turn)) * size.width,
                        y = (glow.center.y + glow.orbit * sin(turn)) * size.height,
                    )
                    val radius = glow.radius * size.width.coerceAtMost(size.height)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(colors[index], Color.Transparent), center, radius),
                        radius = radius,
                        center = center,
                    )
                }
            }
    )
}
