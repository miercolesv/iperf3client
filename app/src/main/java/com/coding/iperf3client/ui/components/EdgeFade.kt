package com.coding.iperf3client.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Distance over which content goes from fully visible to gone. */
private val FadeLength = 20.dp

/**
 * Hides scrolling content within [top] and [bottom] of the edges, fading it out on the way there.
 * It makes the content itself transparent instead of covering it, as the background behind it moves.
 */
fun Modifier.edgeFade(top: Dp, bottom: Dp): Modifier = this
    // Blending away needs a layer of its own, or it would take the background along
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = FadeLength.toPx()
        val topHeight = top.toPx()
        if (topHeight > 0) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = (topHeight - fade).coerceAtLeast(0f),
                    endY = topHeight,
                ),
                size = Size(size.width, topHeight),
                blendMode = BlendMode.DstIn,
            )
        }
        val bottomHeight = bottom.toPx()
        if (bottomHeight > 0) {
            val start = size.height - bottomHeight
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = start,
                    endY = (start + fade).coerceAtMost(size.height),
                ),
                topLeft = Offset(0f, start),
                size = Size(size.width, bottomHeight),
                blendMode = BlendMode.DstIn,
            )
        }
    }
