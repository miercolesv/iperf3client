package com.coding.iperf3client.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.ui.format.Measurement
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.tabularNumbers

data class Stat(val label: String, val measurement: Measurement)

/** Figures two to a row, where an odd one out takes a row of its own. */
@Composable
fun StatGrid(stats: List<Stat>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
        maxItemsInEachRow = 2,
    ) {
        stats.forEach { StatTile(it, Modifier.weight(1f)) }
    }
}

@Composable
private fun StatTile(stat: Stat, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
    ) {
        Column(Modifier.padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium)) {
            Text(
                text = stat.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            val unitStyle = MaterialTheme.typography.bodyMedium.toSpanStyle()
                .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = measurementText(stat.measurement, unitStyle),
                style = MaterialTheme.typography.titleLargeEmphasized.tabularNumbers(),
                maxLines = 1,
            )
        }
    }
}

/** [measurement] on one line, with its unit in [unitStyle]. */
fun measurementText(measurement: Measurement, unitStyle: SpanStyle) = buildAnnotatedString {
    append(measurement.value)
    if (measurement.unit.isNotEmpty()) {
        append(' ')
        withStyle(unitStyle) { append(measurement.unit) }
    }
}
