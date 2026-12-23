package com.coding.iperf3client.ui.result

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.data.TestResult
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.Protocol
import com.coding.iperf3client.iperf.Rate
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.Stat
import com.coding.iperf3client.ui.components.StatGrid
import com.coding.iperf3client.ui.components.ThroughputChart
import com.coding.iperf3client.ui.components.measurementText
import com.coding.iperf3client.ui.format.Measurement
import com.coding.iperf3client.ui.format.formatBytes
import com.coding.iperf3client.ui.format.formatDecimal
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.directionColors
import com.coding.iperf3client.ui.theme.tabularNumbers

/** Everything there is to say about a finished test, as a list of cards. */
@Composable
fun ResultContent(result: TestResult, speedUnit: SpeedUnit, modifier: Modifier = Modifier) {
    val samples = result.samples.withoutWarmUp()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium)) {
        result.summary.download?.let { rate ->
            DirectionCard(
                label = stringResource(R.string.download),
                icon = R.drawable.ic_download,
                color = MaterialTheme.directionColors.download,
                rate = rate,
                peak = samples.peakOf(IntervalSample::download),
                protocol = result.config.protocol,
                speedUnit = speedUnit,
            )
        }
        result.summary.upload?.let { rate ->
            DirectionCard(
                label = stringResource(R.string.upload),
                icon = R.drawable.ic_upload,
                color = MaterialTheme.directionColors.upload,
                rate = rate,
                peak = samples.peakOf(IntervalSample::upload),
                protocol = result.config.protocol,
                speedUnit = speedUnit,
            )
        }
        if (samples.isNotEmpty()) {
            GlassCard {
                ThroughputChart(samples, durationSeconds = samples.last().endSeconds, speedUnit = speedUnit)
            }
        }
    }
}

@Composable
private fun DirectionCard(
    label: String,
    @DrawableRes icon: Int,
    color: Color,
    rate: Rate,
    peak: Double?,
    protocol: Protocol,
    speedUnit: SpeedUnit,
) {
    GlassCard {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp), tint = color)
                Text(
                    text = stringResource(R.string.average_of, label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val unitStyle = MaterialTheme.typography.titleLarge.toSpanStyle()
                .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = measurementText(formatSpeed(rate.bitsPerSecond, speedUnit), unitStyle),
                style = MaterialTheme.typography.displayMediumEmphasized.tabularNumbers(),
                maxLines = 1,
            )
        }
        StatGrid(rate.stats(peak, protocol, speedUnit))
    }
}

@Composable
private fun Rate.stats(peak: Double?, protocol: Protocol, speedUnit: SpeedUnit): List<Stat> = buildList {
    peak?.let { add(Stat(stringResource(R.string.peak), formatSpeed(it, speedUnit))) }
    add(Stat(stringResource(R.string.transferred), formatBytes(bytes)))
    when (protocol) {
        Protocol.Tcp -> retransmits?.let {
            add(Stat(stringResource(R.string.retransmits), Measurement(it.toString(), "")))
        }

        Protocol.Udp -> {
            jitterMs?.let { add(Stat(stringResource(R.string.jitter), Measurement(formatDecimal(it), "ms"))) }
            lostPercent?.let { add(Stat(stringResource(R.string.packet_loss), Measurement(formatDecimal(it), "%"))) }
        }
    }
}

/** The setup of a test on one line, such as "TCP · 4 streams · 10 s each way". */
@Composable
fun TestConfig.description(): String = listOf(
    protocol.label(),
    pluralStringResource(R.plurals.streams, streams, streams),
    stringResource(if (turns.size > 1) R.string.seconds_each_way else R.string.seconds_value, durationSeconds),
).joinToString(" · ")

/** The setup of the test behind this result, which also tells when it did not run in full. */
@Composable
fun TestResult.description(): String =
    if (stoppedEarly) "${config.description()} · ${stringResource(R.string.stopped_early)}" else config.description()

@Composable
fun Protocol.label(): String = stringResource(
    when (this) {
        Protocol.Tcp -> R.string.tcp
        Protocol.Udp -> R.string.udp
    }
)

fun List<IntervalSample>.withoutWarmUp(): List<IntervalSample> = filterNot { it.omitted }

private fun List<IntervalSample>.peakOf(direction: (IntervalSample) -> Rate?): Double? =
    mapNotNull { direction(it)?.bitsPerSecond }.maxOrNull()
