package com.coding.iperf3client.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.Rate
import com.coding.iperf3client.ui.format.formatDecimal
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.directionColors
import com.coding.iperf3client.ui.theme.tabularNumbers
import kotlin.math.abs

private val CurveDetail = 2.dp
private val WaveLength = 44.dp
private val WaveHeight = 5.dp

/** One line of a chart. */
private class Series(val label: String, val color: Color, val rateOf: (IntervalSample) -> Rate?)

@Composable
private fun seriesOf(samples: List<IntervalSample>): List<Series> {
    val colors = MaterialTheme.directionColors
    return listOf(
        Series(stringResource(R.string.download), colors.download, IntervalSample::download),
        Series(stringResource(R.string.upload), colors.upload, IntervalSample::upload),
    ).filter { series -> samples.any { series.rateOf(it) != null } }
}

/**
 * Throughput over time. Touching it reads out the interval under the finger.
 *
 * @param samples Without the warm-up, whose clock overlaps with that of the test itself.
 * @param durationSeconds Length of the time axis, which stands still while a test fills it up.
 * @param isWaving Whether the lines roll along as waves, to show that a test is under way. They
 *   settle into their exact course once it is not.
 */
@Composable
fun ThroughputChart(
    samples: List<IntervalSample>,
    durationSeconds: Double,
    speedUnit: SpeedUnit,
    modifier: Modifier = Modifier,
    isWaving: Boolean = false,
) {
    val series = seriesOf(samples)
    val bitsPerDisplayUnit = if (speedUnit == SpeedUnit.BytesPerSecond) 8 else 1
    val peak = samples.maxOfOrNull { sample -> series.maxOfOrNull { it.rateOf(sample)?.bitsPerSecond ?: 0.0 } ?: 0.0 } ?: 0.0
    val ticks = axisTicks(peak / bitsPerDisplayUnit).map { it * bitsPerDisplayUnit }
    val top by animateFloatAsState(
        ticks.last().toFloat(),
        MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "axis top",
    )
    // Glides along one report behind, as the curve up to a point is only final once the next is known
    val newestShown = if (isWaving && samples.size > 1) samples[samples.size - 2] else samples.lastOrNull()
    val shownSeconds by animateFloatAsState(
        newestShown?.endSeconds?.toFloat() ?: 0f,
        tween(GLIDE_MILLIS, easing = LinearEasing),
        label = "shown",
    )
    val wave = rememberWave(isWaving)
    var touched by remember { mutableStateOf<Int?>(null) }
    val touchedSample = touched?.let(samples::getOrNull)

    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant).tabularNumbers()
    val surface = scheme.surfaceContainerHigh
    val textMeasurer = rememberTextMeasurer()
    val description = LocalResources.current.getString(
        R.string.chart_description,
        formatSpeed(peak, speedUnit).toString(),
    )
    val currentSamples by rememberUpdatedState(samples)
    val timeAxis = maxOf(durationSeconds, samples.lastOrNull()?.endSeconds ?: 0.0, 1.0)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall)) {
        ChartHeader(series, touchedSample, speedUnit)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .semantics { contentDescription = description }
                .pointerInput(timeAxis) {
                    fun pick(x: Float) {
                        val time = x / size.width * timeAxis
                        touched = currentSamples.indices.minByOrNull { abs(currentSamples[it].endSeconds - time) }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pick(down.position.x)
                        horizontalDrag(down.id) {
                            pick(it.position.x)
                            it.consume()
                        }
                        touched = null
                    }
                }
        ) {
            val axisHeight = 20.dp.toPx()
            val plot = Size(size.width, size.height - axisHeight)
            fun position(sample: IntervalSample, rate: Rate) = Offset(
                x = (sample.endSeconds / timeAxis * plot.width).toFloat(),
                y = plot.height * (1 - (rate.bitsPerSecond / top).toFloat()),
            )

            ticks.forEach { tick ->
                val y = plot.height * (1 - (tick / top).toFloat())
                if (y >= -1f) drawLine(scheme.outlineVariant.copy(alpha = 0.5f), Offset(0f, y), Offset(plot.width, y), 1.dp.toPx())
            }
            series.forEach { line ->
                val points = samples.mapNotNull { sample -> line.rateOf(sample)?.let { position(sample, it) } }
                val shown = points.curved(CurveDetail.toPx()).upTo((shownSeconds / timeAxis * plot.width).toFloat())
                drawSeries(shown, line.color, plot, surface, wave)
            }
            touchedSample?.let { sample ->
                val x = (sample.endSeconds / timeAxis * plot.width).toFloat()
                drawLine(scheme.onSurfaceVariant, Offset(x, 0f), Offset(x, plot.height), 1.dp.toPx())
                series.forEach { line -> line.rateOf(sample)?.let { drawMarker(position(sample, it), line.color, surface) } }
            }
            drawAxisLabels(ticks, top, timeAxis, plot, speedUnit, textMeasurer, labelStyle)
        }
    }
}

/** The legend, which turns into a readout while the chart is being touched. */
@Composable
private fun ChartHeader(series: List<Series>, touched: IntervalSample?, speedUnit: SpeedUnit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceLarge)) {
        val style = MaterialTheme.typography.labelLarge.tabularNumbers()
        if (touched == null && series.size < 2) {
            Text(stringResource(R.string.speed_over_time), style = style)
            return@FlowRow
        }
        series.forEach { line ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).background(line.color, CircleShape))
                val rate = touched?.let(line.rateOf)
                Text(if (rate == null) line.label else formatSpeed(rate.bitsPerSecond, speedUnit).toString(), style = style)
            }
        }
        if (touched != null) {
            Text(
                text = stringResource(
                    R.string.time_range,
                    formatDecimal(touched.startSeconds, 1),
                    formatDecimal(touched.endSeconds, 1),
                ),
                style = style,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The line through these points as far as [x], ending in between two of them if need be. Empty before the first. */
private fun List<Offset>.upTo(x: Float): List<Offset> {
    // Half a pixel of tolerance, as rounding could hide a point that has just been reached
    val next = indexOfFirst { it.x > x + 0.5f }
    if (next < 0) return this
    if (next == 0) return emptyList()
    val from = this[next - 1]
    return take(next) + lerp(from, this[next], ((x - from.x) / (this[next].x - from.x)).coerceIn(0f, 1f))
}

private fun DrawScope.drawSeries(points: List<Offset>, color: Color, plot: Size, surface: Color, wave: Wave? = null) {
    if (points.isEmpty()) return
    if (points.size > 1) {
        val strength = wave?.strength ?: 0f
        val course = if (wave != null && strength > 0f) {
            points.waving(WaveLength.toPx(), WaveHeight.toPx() * strength, wave.phase, floor = plot.height)
        } else {
            points
        }
        val line = Path().apply {
            moveTo(course.first().x, course.first().y)
            course.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, plot.height)
            lineTo(points.first().x, plot.height)
            close()
        }
        drawPath(area, color.copy(alpha = 0.12f))
        drawPath(line, color, style = Stroke((2 + strength).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    drawMarker(points.last(), color, surface)
}

/** A dot with a ring in the color of the card, which keeps it readable on top of a line. */
private fun DrawScope.drawMarker(center: Offset, color: Color, ring: Color) {
    drawCircle(ring, 6.dp.toPx(), center)
    drawCircle(color, 4.dp.toPx(), center)
}

private fun DrawScope.drawAxisLabels(
    ticks: List<Double>,
    top: Float,
    timeAxis: Double,
    plot: Size,
    speedUnit: SpeedUnit,
    textMeasurer: TextMeasurer,
    style: TextStyle,
) {
    // Only the topmost value and every other one below it, which is enough to read the scale by
    ticks.reversed().filterIndexed { index, tick -> index % 2 == 0 && tick > 0 }.forEach { tick ->
        val text = textMeasurer.measure(formatSpeed(tick, speedUnit).toString(), style)
        val y = plot.height * (1 - (tick / top).toFloat())
        if (y >= -1f) drawText(text, topLeft = Offset(0f, y + 2.dp.toPx()))
    }
    val labelTop = plot.height + 4.dp.toPx()
    drawText(textMeasurer.measure("0 s", style), topLeft = Offset(0f, labelTop))
    val end = textMeasurer.measure("${formatDecimal(timeAxis, 0)} s", style)
    drawText(end, topLeft = Offset(plot.width - end.size.width, labelTop))
}

/** The course of a test at a glance, without any scale. */
@Composable
fun Sparkline(samples: List<IntervalSample>, modifier: Modifier = Modifier) {
    val series = seriesOf(samples)
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier) {
        val peak = samples.maxOfOrNull { sample -> series.maxOf { it.rateOf(sample)?.bitsPerSecond ?: 0.0 } } ?: return@Canvas
        val end = samples.last().endSeconds
        if (peak <= 0 || end <= 0) return@Canvas
        val margin = 6.dp.toPx()
        val plot = Size(size.width - margin, size.height - margin)
        series.forEach { line ->
            val points = samples.mapNotNull { sample ->
                line.rateOf(sample)?.let { rate ->
                    Offset(
                        x = (sample.endSeconds / end * plot.width).toFloat(),
                        y = margin + (plot.height - margin) * (1 - (rate.bitsPerSecond / peak).toFloat()),
                    )
                }
            }
            drawSeries(points.curved(CurveDetail.toPx()), line.color, plot, surface)
        }
    }
}
