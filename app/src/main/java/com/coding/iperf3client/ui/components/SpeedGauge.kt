package com.coding.iperf3client.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.tabularNumbers

/** One of the speeds a [SpeedGauge] shows. */
data class GaugeReading(
    val label: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    val bitsPerSecond: Double,
)

/** The speed right now, inside a ring that closes as the test nears its end. */
@Composable
fun SpeedGauge(
    readings: List<GaugeReading>,
    progress: Float,
    speedUnit: SpeedUnit,
    status: String,
    isMeasuring: Boolean,
    diameter: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        WavyRing(progress, isWaving = isMeasuring, Modifier.fillMaxSize())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
        ) {
            readings.forEach { Reading(it, speedUnit, large = readings.size == 1) }
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Reading(reading: GaugeReading, speedUnit: SpeedUnit, large: Boolean) {
    // Glides between the reports, which only come in twice a second
    val speed by animateFloatAsState(
        reading.bitsPerSecond.toFloat(),
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "speed",
    )
    val measurement = formatSpeed(speed.toDouble().coerceAtLeast(0.0), speedUnit)
    val typography = MaterialTheme.typography
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = measurement.value,
            style = (if (large) typography.displayLargeEmphasized else typography.displaySmallEmphasized).tabularNumbers(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(reading.icon), reading.label, Modifier.size(20.dp), tint = reading.color)
            Text(measurement.unit, style = typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
